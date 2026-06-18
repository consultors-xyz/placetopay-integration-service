package ec.placetopay.integration.domain.model.vo;

import ec.placetopay.integration.domain.model.PaymentStatus;

public record PaymentSessionResult(
                String requestId,
                String processUrl,
                PaymentStatus status,
                String message) {

}
