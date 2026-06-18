package ec.placetopay.integration.application.usecase;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;

import ec.placetopay.integration.application.command.HandleWebhookCommand;
import ec.placetopay.integration.config.PlaceToPayConfig;
import ec.placetopay.integration.domain.gateway.PaymentGateway;
import ec.placetopay.integration.domain.model.Payment;
import ec.placetopay.integration.domain.model.PaymentStatus;
import ec.placetopay.integration.domain.model.PlaceToPaySession;
import ec.placetopay.integration.domain.model.WebhookNotification;
import ec.placetopay.integration.domain.model.vo.PaymentSessionQueryResult;
import ec.placetopay.integration.domain.repository.PaymentRepository;
import ec.placetopay.integration.domain.repository.PlaceToPaySessionRepository;
import ec.placetopay.integration.domain.repository.WebhookNotificationRepository;
import ec.placetopay.integration.infrastructure.webhook.WebhookSignatureVerifier;
import ec.placetopay.integration.infrastructure.webhook.WebhookSignatureVerifier.VerificationResult;
import ec.placetopay.integration.shared.exception.InvalidWebhookSignatureException;
import ec.placetopay.integration.shared.exception.PaymentGatewayException;
import ec.placetopay.integration.shared.exception.PaymentSessionNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class HandleWebhookUseCase {

    private final WebhookSignatureVerifier signatureVerifier;
    private final PaymentGateway paymentGateway;
    private final PlaceToPaySessionRepository sessionRepository;
    private final PaymentRepository paymentRepository;
    private final WebhookNotificationRepository notificationRepository;
    private final PlaceToPayConfig config;
    private final ObjectMapper objectMapper;

    public PlaceToPaySession execute(HandleWebhookCommand cmd) {
        String rawRequest = serialize(cmd);

        try {
            // 1. Validar firma
            verifySignature(cmd);
            log.info("Webhook signature verified for requestId: {}", cmd.requestId());

            // 2. Buscar sesión
            PlaceToPaySession session = findSession(cmd.requestId());

            // 3. Consultar PlaceToPay
            PaymentSessionQueryResult result = paymentGateway.querySession(
                    Integer.parseInt(cmd.requestId()));
            String rawResponse = serialize(result);

            // 4. Actualizar Payment.status
            PaymentStatus newStatus = PaymentStatus.fromGatewayStatus(result.status().name());
            Payment payment = paymentRepository.findById(session.getPaymentId())
                    .orElseThrow(() -> new PaymentSessionNotFoundException(cmd.requestId()));
            payment.updateStatus(newStatus);
            paymentRepository.save(payment);
            log.info("Payment {} updated: status={}", session.getPaymentId(), newStatus);

            // 5. WebhookNotification: firmado OK
            saveNotification(cmd, rawRequest, rawResponse, true);

            return session;

        } catch (InvalidWebhookSignatureException e) {
            saveNotification(cmd, rawRequest, null, false);
            throw e;

        } catch (PaymentSessionNotFoundException e) {
            saveNotification(cmd, rawRequest, null, false);
            throw e;

        } catch (Exception e) {
            log.error("Error processing webhook for requestId {}: {}", cmd.requestId(), e.getMessage());
            saveNotification(cmd, rawRequest, null, false);
            throw new PaymentGatewayException("Webhook processing failed: " + e.getMessage(), e);
        }
    }

    private void saveNotification(HandleWebhookCommand cmd, String rawRequest,
                                   String rawResponse, boolean signed) {
        try {
            WebhookNotification n = WebhookNotification.builder()
                    .id(UUID.randomUUID().toString())
                    .requestId(cmd.requestId())
                    .signature(cmd.signature())
                    .signed(signed)
                    .rawRequest(rawRequest)
                    .rawResponse(rawResponse != null ? rawResponse : "")
                    .build();
            notificationRepository.save(n);
        } catch (Exception e) {
            log.error("Failed to save WebhookNotification: {}", e.getMessage());
        }
    }

    private void verifySignature(HandleWebhookCommand cmd) {
        VerificationResult result = signatureVerifier.verify(
                cmd.requestId(), cmd.status(), cmd.date(),
                cmd.signature(), config.getSecretKey());
        if (!result.valid()) {
            log.error("Invalid webhook signature for requestId {}: {}", cmd.requestId(), result.reason());
            throw new InvalidWebhookSignatureException(cmd.requestId());
        }
    }

    private PlaceToPaySession findSession(String requestId) {
        try {
            return sessionRepository.findByRequestId(Integer.parseInt(requestId))
                    .orElseThrow(() -> new PaymentSessionNotFoundException(requestId));
        } catch (NumberFormatException e) {
            throw new PaymentSessionNotFoundException(requestId);
        }
    }

    private String serialize(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "{\"error\":\"serialization failed\"}";
        }
    }
}
