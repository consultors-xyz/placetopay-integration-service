package ec.placetopay.integration.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "webhook_notification")
public class WebhookNotificationEntity {
    @Id
    private String id;
    private String requestId;
    @Column(length = 512)
    private String signature;
    private boolean signed;
    @Lob
    @Column(columnDefinition = "CLOB")
    private String rawRequest;
    @Lob
    @Column(columnDefinition = "CLOB")
    private String rawResponse;
    @Column(columnDefinition = "TIMESTAMP")
    private LocalDateTime receivedAt;

    // getters & setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getRequestId() { return requestId; }
    public void setRequestId(String rid) { this.requestId = rid; }
    public String getSignature() { return signature; }
    public void setSignature(String s) { this.signature = s; }
    public boolean isSigned() { return signed; }
    public void setSigned(boolean s) { this.signed = s; }
    public String getRawRequest() { return rawRequest; }
    public void setRawRequest(String r) { this.rawRequest = r; }
    public String getRawResponse() { return rawResponse; }
    public void setRawResponse(String r) { this.rawResponse = r; }
    public LocalDateTime getReceivedAt() { return receivedAt; }
    public void setReceivedAt(LocalDateTime t) { this.receivedAt = t; }
}
