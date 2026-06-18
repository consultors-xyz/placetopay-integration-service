package ec.placetopay.integration.infrastructure.gateway.placetopay.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record PlaceToPaySessionRequest(
        PlaceToPayAuthDto auth,
        PaymentDto payment,
        String expiration,
        String returnUrl,
        String ipAddress,
        String userAgent,
        String locale,
        BuyerDto buyer,
        PayerDto payer,
        String cancelUrl,
        Boolean skipResult,
        Boolean noBuyerFill) {

    public PlaceToPaySessionRequest(
            PlaceToPayAuthDto auth,
            PaymentDto payment,
            String expiration,
            String returnUrl,
            String ipAddress,
            String userAgent,
            String locale) {
        this(auth, payment, expiration, returnUrl, ipAddress, userAgent, locale,
                null, null, null, null, null);
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record PaymentDto(
            String reference,
            String description,
            AmountDto amount,
            Boolean allowPartial,
            List<ItemDto> items) {

        public PaymentDto(String reference, String description, AmountDto amount) {
            this(reference, description, amount, null, null);
        }
    }

    public record AmountDto(String currency, Long total) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record BuyerDto(
            String name,
            String surname,
            String email,
            String document,
            String documentType,
            String mobile) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record PayerDto(
            String name,
            String surname,
            String email,
            String document,
            String documentType,
            String mobile) {}

    public record ItemDto(
            String sku,
            String name,
            String category,
            Integer qty,
            Long price,
            Long tax) {}
}
