package ec.placetopay.integration.domain.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Registro de un evento webhook recibido de PlaceToPay.
 * Guarda el request JSON recibido, la firma, si fue validada,
 * y la respuesta de la consulta a PlaceToPay.
 */
public class WebhookNotification {

    private final String id;
    private final String requestId;
    private final String signature;
    private final boolean signed;
    private final String rawRequest;
    private final String rawResponse;
    private final LocalDateTime receivedAt;

    private WebhookNotification(Builder builder) {
        this.id = Objects.requireNonNull(builder.id, "id is required");
        this.requestId = Objects.requireNonNull(builder.requestId, "requestId is required");
        this.signature = builder.signature != null ? builder.signature : "";
        this.signed = builder.signed;
        this.rawRequest = builder.rawRequest != null ? builder.rawRequest : "";
        this.rawResponse = builder.rawResponse != null ? builder.rawResponse : "";
        this.receivedAt = builder.receivedAt != null ? builder.receivedAt : LocalDateTime.now();
    }

    public String getId()              { return id; }
    public String getRequestId()       { return requestId; }
    public String getSignature()       { return signature; }
    public boolean isSigned()          { return signed; }
    public String getRawRequest()      { return rawRequest; }
    public String getRawResponse()     { return rawResponse; }
    public LocalDateTime getReceivedAt() { return receivedAt; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String id;
        private String requestId;
        private String signature;
        private boolean signed;
        private String rawRequest;
        private String rawResponse;
        private LocalDateTime receivedAt;

        public Builder id(String id)               { this.id = id; return this; }
        public Builder requestId(String rid)       { this.requestId = rid; return this; }
        public Builder signature(String sig)       { this.signature = sig; return this; }
        public Builder signed(boolean s)           { this.signed = s; return this; }
        public Builder rawRequest(String r)        { this.rawRequest = r; return this; }
        public Builder rawResponse(String r)       { this.rawResponse = r; return this; }
        public Builder receivedAt(LocalDateTime t) { this.receivedAt = t; return this; }

        public WebhookNotification build() { return new WebhookNotification(this); }
    }
}
