package ec.placetopay.integration.api.rest;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ec.placetopay.integration.application.command.HandleWebhookCommand;
import ec.placetopay.integration.application.usecase.HandleWebhookUseCase;
import ec.placetopay.integration.config.PlaceToPayConfig;
import ec.placetopay.integration.domain.model.PlaceToPaySession;
import ec.placetopay.integration.domain.model.WebhookNotification;
import ec.placetopay.integration.domain.repository.PlaceToPaySessionRepository;
import ec.placetopay.integration.domain.repository.WebhookNotificationRepository;
import ec.placetopay.integration.infrastructure.webhook.WebhookSignatureVerifier;
import ec.placetopay.integration.shared.exception.InvalidWebhookSignatureException;
import ec.placetopay.integration.shared.exception.PaymentSessionNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/v1/webhook")
@RequiredArgsConstructor
public class WebhookController {

    private final HandleWebhookUseCase handleWebhookUseCase;
    private final WebhookNotificationRepository notificationRepository;
    private final PlaceToPaySessionRepository sessionRepository;
    private final PlaceToPayConfig config;
    private final WebhookSignatureVerifier signatureVerifier;

    // ── recepción de webhooks ────────────────────────────────────────

    @PostMapping("/payment")
    public ResponseEntity<Map<String, String>> handlePaymentNotification(
            @RequestBody Map<String, Object> payload) {

        HandleWebhookCommand cmd = parseWebhookPayload(payload);

        if (cmd.requestId() == null || cmd.status() == null) {
            log.warn("Received webhook with missing requestId or status");
            return ResponseEntity.badRequest().body(Map.of("error", "Missing required fields"));
        }

        try {
            handleWebhookUseCase.execute(cmd);
            log.info("Webhook processed successfully for requestId: {}", cmd.requestId());
            return ResponseEntity.ok(Map.of("status", "OK"));
        } catch (InvalidWebhookSignatureException e) {
            log.error("Invalid signature for webhook: {}", e.getMessage());
            return ResponseEntity.status(403)
                    .body(Map.of("error", "Forbidden: signature does not match SHA-1 or SHA-256"));
        } catch (PaymentSessionNotFoundException e) {
            log.error("Session not found for webhook: {}", e.getMessage());
            return ResponseEntity.status(404).body(Map.of("error", "Session not found"));
        }
    }

    // ── endpoints de prueba ──────────────────────────────────────────

    @GetMapping("/notifications")
    public ResponseEntity<List<WebhookNotification>> listNotifications() {
        return ResponseEntity.ok(notificationRepository.findAll());
    }

    /**
     * Genera un payload de prueba listo para enviar al endpoint POST /api/webhook/payment.
     * <p>
     * Usa la sesión PlaceToPay existente para obtener requestId y reference,
     * y genera una firma SHA-256 válida con la secretKey configurada.
     *
     * <pre>
     * GET /api/webhook/notifications/{requestId}
     *
     * Response:
     * {
     *   "requestId": "1048331",
     *   "status": { "status": "APPROVED", "reason": "00", "message": "...", "date": "..." },
     *   "reference": "INV-2026-001",
     *   "signature": "sha256:e70896..."
     * }
     * </pre>
     */
    @GetMapping("/notifications/{requestId}")
    public ResponseEntity<?> generateTestPayload(@PathVariable String requestId) {
        try {
            int rid = Integer.parseInt(requestId);
            PlaceToPaySession session = sessionRepository.findByRequestId(rid)
                    .orElse(null);

            if (session == null) {
                return ResponseEntity.status(404)
                        .body(Map.of("error", "PlaceToPaySession not found for requestId: " + requestId));
            }

            String status = "APPROVED";
            String date = ZonedDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
            String signature = "sha256:" + signatureVerifier.generateSignature(requestId, status, date, config.getSecretKey());

            Map<String, Object> statusNode = new LinkedHashMap<>();
            statusNode.put("status", status);
            statusNode.put("reason", "00");
            statusNode.put("message", "La petición ha sido aprobada exitosamente");
            statusNode.put("date", date);

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("requestId", requestId);
            payload.put("status", statusNode);
            payload.put("reference", "INV-2026-001");
            payload.put("signature", signature);

            log.info("Test webhook payload generated for requestId: {} | signature={}", requestId, signature);
            return ResponseEntity.ok(payload);

        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Invalid requestId: " + requestId));
        }
    }

    // ── mapeo de payload ─────────────────────────────────────────────

    private HandleWebhookCommand parseWebhookPayload(Map<String, Object> payload) {
        Map<String, String> statusNode = extractStatusNode(payload).orElse(null);

        return new HandleWebhookCommand(
                stringField(payload, "requestId").orElse(null),
                stringField(payload, "reference").orElse(null),
                statusField(statusNode, "status").orElse(null),
                statusField(statusNode, "reason").orElse(null),
                statusField(statusNode, "message").orElse(null),
                statusField(statusNode, "date").orElse(null),
                stringField(payload, "signature").orElse(null));
    }

    @SuppressWarnings("unchecked")
    private Optional<Map<String, String>> extractStatusNode(Map<String, Object> payload) {
        return Optional.ofNullable(payload.get("status"))
                .filter(Map.class::isInstance)
                .map(m -> (Map<String, String>) m);
    }

    private Optional<String> stringField(Map<String, Object> map, String key) {
        return Optional.ofNullable(map)
                .flatMap(m -> Optional.ofNullable(m.get(key)))
                .map(Object::toString);
    }

    private Optional<String> statusField(Map<String, String> map, String key) {
        return Optional.ofNullable(map)
                .flatMap(m -> Optional.ofNullable(m.get(key)));
    }
}
