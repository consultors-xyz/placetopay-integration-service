package ec.placetopay.integration.application.usecase;

import java.util.List;

import org.springframework.stereotype.Component;

import ec.placetopay.integration.domain.gateway.PaymentGateway;
import ec.placetopay.integration.domain.model.Payment;
import ec.placetopay.integration.domain.model.PaymentStatus;
import ec.placetopay.integration.domain.model.PlaceToPaySession;
import ec.placetopay.integration.domain.model.vo.PaymentSessionQueryResult;
import ec.placetopay.integration.domain.repository.PaymentRepository;
import ec.placetopay.integration.domain.repository.PlaceToPaySessionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReconcileTransactionsUseCase {

    private static final int STALE_MINUTES = 30;

    private final PaymentRepository paymentRepository;
    private final PlaceToPaySessionRepository sessionRepository;
    private final PaymentGateway paymentGateway;

    /** Cron: solo pagos con más de {@value #STALE_MINUTES} min en estado pendiente. */
    public void execute() {
        execute(false);
    }

    /**
     * @param allPending true = todos los pagos pendientes (manual);
     *                   false = solo los que tienen > {@value #STALE_MINUTES} min (cron)
     */
    public void execute(boolean allPending) {
        List<Payment> pendingPayments = allPending
                ? paymentRepository.findAllPending()
                : paymentRepository.findPendingOlderThan(STALE_MINUTES);

        log.info("Reconciliation (allPending={}): {} payments to process", allPending, pendingPayments.size());

        if (pendingPayments.isEmpty()) {
            return;
        }

        int updated = 0;
        int skipped = 0;
        int errors = 0;

        for (Payment payment : pendingPayments) {
            try {
                PlaceToPaySession session = sessionRepository.findByPaymentId(payment.getId())
                        .orElse(null);
                if (session == null) {
                    log.warn("Reconciliation: no session for paymentId={}", payment.getId());
                    skipped++;
                    continue;
                }

                PaymentSessionQueryResult result = paymentGateway.querySession(session.getRequestId());
                PaymentStatus newStatus = PaymentStatus.fromGatewayStatus(
                        result.status() != null ? result.status().name() : null);

                if (newStatus != payment.getStatus()) {
                    log.info("Reconciliation: paymentId={} {} → {}",
                            payment.getId(), payment.getStatus(), newStatus);
                    payment.updateStatus(newStatus);
                    paymentRepository.save(payment);
                    updated++;
                }
            } catch (Exception e) {
                errors++;
                log.error("Reconciliation failed for paymentId={}: {}", payment.getId(), e.getMessage());
            }
        }

        log.info("Reconciliation done: {} updated, {} skipped, {} errors", updated, skipped, errors);
    }
}
