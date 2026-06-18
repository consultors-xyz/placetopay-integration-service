package ec.placetopay.integration.application.command;

public record CreatePaymentSessionCommand(
        String reference,
        String description,
        Long amountTotal,
        String currency,
        String buyerEmail,
        String returnUrl,
        String ipAddress,
        String userAgent,
        String buyerName,
        String buyerSurname,
        String buyerDocument,
        String buyerDocumentType,
        String buyerMobile) {
}
