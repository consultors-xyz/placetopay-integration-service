package ec.placetopay.integration.infrastructure.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import ec.placetopay.integration.application.usecase.ReconcileTransactionsUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class TransactionReconciliationJob {
    private final ReconcileTransactionsUseCase reconcileTransactionsUseCase;

    @Scheduled(fixedDelayString = "${placetopay.reconciliation-interval-ms:600000}")
    public void reconcile() {
        log.info("Starting scheduled reconciliation...");
        try {
            reconcileTransactionsUseCase.execute();
        } catch (Exception e) {
            log.error("Scheduled reconciliation failed: {}", e.getMessage(), e);
        }
    }
}
