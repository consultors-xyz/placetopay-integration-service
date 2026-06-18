package ec.placetopay.integration.application.usecase;

import org.springframework.stereotype.Component;

import ec.placetopay.integration.domain.model.Payment;
import ec.placetopay.integration.domain.model.PaymentStatus;
import ec.placetopay.integration.domain.repository.PaymentRepository;
import ec.placetopay.integration.shared.exception.PaymentSessionNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Actualiza manualmente el estado de un pago.
 * Para testing y contingencias operativas.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UpdatePaymentStatusUseCase {

    private final PaymentRepository paymentRepository;

    public record Result(String paymentId, String status, String updatedAt) {}

    public Result execute(String paymentId, PaymentStatus newStatus) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new PaymentSessionNotFoundException(paymentId));

        PaymentStatus oldStatus = payment.getStatus();
        payment.updateStatus(newStatus);
        paymentRepository.save(payment);

        log.info("Payment {} manually updated: {} → {}", paymentId, oldStatus, newStatus);
        return new Result(
                payment.getId(),
                payment.getStatus().name(),
                payment.getUpdatedAt() != null ? payment.getUpdatedAt().toString() : "");
    }
}
