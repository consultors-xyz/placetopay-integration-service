package ec.placetopay.integration.domain.model.vo;

public record PaymentSessionParams(
                String reference,
                String description,
                Long amountTotal,
                String currency,
                String buyerEmail,
                String returnUrl,
                String ipAddress,
                String userAgent,
                Buyer buyer) {
}
