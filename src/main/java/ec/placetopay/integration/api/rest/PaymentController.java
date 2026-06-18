package ec.placetopay.integration.api.rest;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ec.placetopay.integration.api.request.CreateSessionRequest;
import ec.placetopay.integration.api.response.CreateSessionResponse;
import ec.placetopay.integration.api.response.QuerySessionResponse;
import ec.placetopay.integration.application.command.CreatePaymentSessionCommand;
import ec.placetopay.integration.application.usecase.CreatePaymentSessionUseCase;
import ec.placetopay.integration.application.usecase.CreatePaymentSessionUseCase.Result;
import ec.placetopay.integration.application.usecase.QueryPaymentStatusUseCase;
import ec.placetopay.integration.application.usecase.ReconcileTransactionsUseCase;
import ec.placetopay.integration.application.usecase.UpdatePaymentStatusUseCase;
import ec.placetopay.integration.domain.model.PaymentStatus;
import ec.placetopay.integration.domain.model.vo.PaymentSessionQueryResult;
import ec.placetopay.integration.shared.exception.PaymentSessionNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/payment")
@RequiredArgsConstructor
public class PaymentController {

    private final CreatePaymentSessionUseCase createSessionUseCase;
    private final QueryPaymentStatusUseCase queryPaymentStatusUseCase;
    private final ReconcileTransactionsUseCase reconcileTransactionsUseCase;
    private final UpdatePaymentStatusUseCase updatePaymentStatusUseCase;

    @PostMapping("/session")
    public ResponseEntity<CreateSessionResponse> createSession(
            @Valid @RequestBody CreateSessionRequest request) {

        CreatePaymentSessionCommand cmd = new CreatePaymentSessionCommand(
                request.reference(), request.description(), request.amountTotal(),
                request.currency(), request.buyerEmail(), request.returnUrl(),
                request.ipAddress(), request.userAgent(), request.buyerName(),
                request.buyerSurname(), request.buyerDocument(),
                request.buyerDocumentType(), request.buyerMobile());

        Result result = createSessionUseCase.execute(cmd);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new CreateSessionResponse(
                        result.paymentId(),
                        result.requestId(),
                        result.processUrl()));
    }

    @GetMapping("/session/{requestId}")
    public ResponseEntity<QuerySessionResponse> querySession(
            @PathVariable String requestId) {
        PaymentSessionQueryResult result = queryPaymentStatusUseCase.execute(requestId);
        return ResponseEntity.ok(QuerySessionResponse.from(result));
    }

    /**
     * Actualiza manualmente el estado de un pago. Para testing.
     *
     * <pre>
     * PUT /api/payment/{paymentId}/status
     * Body: { "status": "APPROVED" }
     * </pre>
     */
    @PutMapping("/{paymentId}/status")
    public ResponseEntity<?> updateStatus(@PathVariable String paymentId,
            @RequestBody Map<String, String> body) {

        String newStatus = body.get("status");
        if (newStatus == null || newStatus.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "status is required"));
        }

        try {
            PaymentStatus status = PaymentStatus.valueOf(newStatus.toUpperCase());
            UpdatePaymentStatusUseCase.Result result = updatePaymentStatusUseCase.execute(paymentId, status);
            return ResponseEntity.ok(Map.of(
                    "paymentId", result.paymentId(),
                    "status", result.status(),
                    "updatedAt", result.updatedAt()));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Invalid status: " + newStatus));
        } catch (PaymentSessionNotFoundException e) {
            return ResponseEntity.status(404)
                    .body(Map.of("error", "Payment not found: " + paymentId));
        }
    }

    /**
     * Fuerza la ejecución manual de la reconciliación de pagos pendientes.
     * Para contingencias cuando el cron automático no es suficiente.
     *
     * <pre>
     * POST /api/payment/reconciliation
     * </pre>
     */
    @PostMapping("/reconciliation")
    public ResponseEntity<Map<String, Object>> forceReconciliation() {
        long start = System.currentTimeMillis();
        reconcileTransactionsUseCase.execute(true); // true = todos los pendientes, sin filtro de tiempo
        long elapsed = System.currentTimeMillis() - start;

        return ResponseEntity.ok(Map.of(
                "message", "Reconciliation completed",
                "elapsedMs", elapsed));
    }
}
