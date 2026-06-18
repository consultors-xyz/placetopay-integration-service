package ec.placetopay.integration.application.usecase;

import org.springframework.stereotype.Component;

import ec.placetopay.integration.domain.gateway.PaymentGateway;
import ec.placetopay.integration.domain.model.Payment;
import ec.placetopay.integration.domain.model.PaymentStatus;
import ec.placetopay.integration.domain.model.PlaceToPaySession;
import ec.placetopay.integration.domain.model.vo.PaymentSessionQueryResult;
import ec.placetopay.integration.domain.repository.PaymentRepository;
import ec.placetopay.integration.domain.repository.PlaceToPaySessionRepository;
import ec.placetopay.integration.shared.exception.PaymentSessionNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class QueryPaymentStatusUseCase {

    private final PaymentGateway paymentGateway;
    private final PlaceToPaySessionRepository sessionRepository;
    private final PaymentRepository paymentRepository;

    public PaymentSessionQueryResult execute(String requestId) {
        int rid = parseRequestId(requestId);

        PlaceToPaySession session = sessionRepository.findByRequestId(rid)
                .orElseThrow(() -> new PaymentSessionNotFoundException(requestId));

        PaymentSessionQueryResult result = paymentGateway.querySession(rid);

        // Sincronizar Payment.status si cambió
        PaymentStatus newStatus = PaymentStatus.fromGatewayStatus(
                result.status() != null ? result.status().name() : null);
        Payment payment = paymentRepository.findById(session.getPaymentId())
                .orElseThrow(() -> new PaymentSessionNotFoundException(requestId));

        if (newStatus != payment.getStatus()) {
            payment.updateStatus(newStatus);
            paymentRepository.save(payment);
            log.info("Payment {} synced: {} → {}", requestId, payment.getStatus(), newStatus);
        }

        return result;
    }

    private int parseRequestId(String requestId) {
        try {
            return Integer.parseInt(requestId);
        } catch (NumberFormatException e) {
            throw new PaymentSessionNotFoundException(requestId);
        }
    }
}
