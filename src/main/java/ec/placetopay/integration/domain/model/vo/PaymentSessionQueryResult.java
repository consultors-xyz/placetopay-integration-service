package ec.placetopay.integration.domain.model.vo;

import ec.placetopay.integration.domain.model.PaymentStatus;
import java.util.List;

public record PaymentSessionQueryResult(
        Integer requestId,
        PaymentStatus status,
        String statusReason,
        String statusMessage,
        String statusDate,
        List<Transaction> transactions) {

    public boolean isFinal() {
        return status != null && status.isFinal();
    }
}
