package ec.placetopay.integration.api.response;

import ec.placetopay.integration.domain.model.vo.PaymentSessionQueryResult;
import ec.placetopay.integration.domain.model.vo.Transaction;

import java.util.List;

public record QuerySessionResponse(
        Integer requestId,
        String status,
        String statusReason,
        String statusMessage,
        String statusDate,
        List<TransactionSummary> transactions) {

    public record TransactionSummary(
            String reference,
            String status,
            String authorization,
            String paymentDate,
            String totalAmount,
            String currency) {
    }

    public static QuerySessionResponse from(PaymentSessionQueryResult result) {
        List<TransactionSummary> txns = null;
        if (result.transactions() != null) {
            txns = result.transactions().stream()
                    .map(QuerySessionResponse::toSummary)
                    .toList();
        }
        return new QuerySessionResponse(
                result.requestId(),
                result.status() != null ? result.status().name() : null,
                result.statusReason(),
                result.statusMessage(),
                result.statusDate(),
                txns);
    }

    private static TransactionSummary toSummary(Transaction tx) {
        return new TransactionSummary(
                tx.reference(),
                tx.status() != null ? tx.status().name() : null,
                tx.authorization(),
                tx.paymentDate() != null ? tx.paymentDate().toString() : null,
                tx.totalAmount() != null ? tx.totalAmount().toPlainString() : null,
                tx.currency());
    }
}
