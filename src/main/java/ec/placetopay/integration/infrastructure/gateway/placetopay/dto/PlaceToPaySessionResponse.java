package ec.placetopay.integration.infrastructure.gateway.placetopay.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PlaceToPaySessionResponse(
        StatusDto status,
        Integer requestId,
        String processUrl,
        List<PaymentDto> payment,
        SubscriptionDto subscription) {

    public PlaceToPaySessionResponse(StatusDto status, Integer requestId, String processUrl) {
        this(status, requestId, processUrl, null, null);
    }

    public record StatusDto(
            String status,
            String reason,
            String message,
            String date) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PaymentDto(
            String reference,
            String description,
            AmountDto amount,
            StatusDto status,
            String authorization,
            String receipt,
            @JsonProperty("paymentMethod") String paymentMethod,
            @JsonProperty("paymentMethodName") String paymentMethodName,
            String franchise,
            @JsonProperty("issuerName") String issuerName,
            @JsonProperty("lastDigits") String lastDigits,
            Integer installments,
            @JsonProperty("paymentDate") String paymentDate,
            List<TaxDto> taxes,
            List<DetailDto> details) {
    }

    public record AmountDto(
            String currency,
            BigDecimal total,
            List<TaxDto> taxes,
            List<DetailDto> details) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TaxDto(String kind, BigDecimal amount, BigDecimal base) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record DetailDto(String kind, BigDecimal amount) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SubscriptionDto(
            String type,
            List<InstrumentDto> instrument) {

        public record InstrumentDto(
                String token,
                String subtoken,
                String franchise,
                @JsonProperty("franchiseName") String franchiseName,
                @JsonProperty("issuerName") String issuerName,
                @JsonProperty("lastDigits") String lastDigits,
                @JsonProperty("validUntil") String validUntil,
                Integer installments) {
        }
    }
}
