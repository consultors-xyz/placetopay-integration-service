package ec.placetopay.integration.api.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateSessionRequest(
        @NotBlank String reference,
        @NotBlank String description,
        @NotNull Long amountTotal,
        @NotBlank String currency,
        @Email String buyerEmail,
        @NotBlank String returnUrl,
        @NotBlank String ipAddress,
        @NotBlank String userAgent,
        String buyerName,
        String buyerSurname,
        String buyerDocument,
        String buyerDocumentType,
        String buyerMobile) {
}
