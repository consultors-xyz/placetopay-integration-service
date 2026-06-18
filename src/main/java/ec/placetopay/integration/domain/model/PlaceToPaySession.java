package ec.placetopay.integration.domain.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Aggregate root que representa la sesión creada en el gateway PlaceToPay.
 * <p>
 * Vinculado 1:1 con {@link Payment} vía {@code paymentId}.
 * Contiene los datos técnicos de la integración: requestId, processUrl,
 * y el rawResponse JSON con la respuesta completa de PlaceToPay.
 * El status del pago se gestiona en {@link Payment}.
 */
public class PlaceToPaySession {

    private final String id;
    private final String paymentId;
    private final Integer requestId;
    private final String processUrl;
    private String rawResponse;
    private final LocalDateTime createdAt;

    private PlaceToPaySession(Builder builder) {
        this.id = Objects.requireNonNull(builder.id, "id is required");
        this.paymentId = Objects.requireNonNull(builder.paymentId, "paymentId is required");
        this.requestId = Objects.requireNonNull(builder.requestId, "requestId is required");
        this.processUrl = Objects.requireNonNull(builder.processUrl, "processUrl is required");
        this.rawResponse = builder.rawResponse;
        this.createdAt = builder.createdAt != null ? builder.createdAt : LocalDateTime.now();
    }

    public void setRawResponse(String rawResponse) {
        this.rawResponse = rawResponse;
    }

    // getters
    public String getId()              { return id; }
    public String getPaymentId()       { return paymentId; }
    public Integer getRequestId()      { return requestId; }
    public String getProcessUrl()      { return processUrl; }
    public String getRawResponse()     { return rawResponse; }
    public LocalDateTime getCreatedAt(){ return createdAt; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String id, paymentId, processUrl, rawResponse;
        private Integer requestId;
        private LocalDateTime createdAt;

        public Builder id(String id)               { this.id = id; return this; }
        public Builder paymentId(String pid)       { this.paymentId = pid; return this; }
        public Builder requestId(Integer rid)      { this.requestId = rid; return this; }
        public Builder processUrl(String url)      { this.processUrl = url; return this; }
        public Builder rawResponse(String json)    { this.rawResponse = json; return this; }
        public Builder createdAt(LocalDateTime t)  { this.createdAt = t; return this; }

        public PlaceToPaySession build() { return new PlaceToPaySession(this); }
    }
}
