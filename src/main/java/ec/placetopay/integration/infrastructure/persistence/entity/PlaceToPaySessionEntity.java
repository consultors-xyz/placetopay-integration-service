package ec.placetopay.integration.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "placetopay_session")
public class PlaceToPaySessionEntity {
    @Id
    private String id;
    private String paymentId;
    private Integer requestId;
    private String processUrl;
    @Lob
    @Column(columnDefinition = "CLOB")
    private String rawResponse;
    @Column(columnDefinition = "TIMESTAMP")
    private LocalDateTime createdAt;

    // getters & setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getPaymentId() { return paymentId; }
    public void setPaymentId(String pid) { this.paymentId = pid; }
    public Integer getRequestId() { return requestId; }
    public void setRequestId(Integer rid) { this.requestId = rid; }
    public String getProcessUrl() { return processUrl; }
    public void setProcessUrl(String url) { this.processUrl = url; }
    public String getRawResponse() { return rawResponse; }
    public void setRawResponse(String r) { this.rawResponse = r; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime t) { this.createdAt = t; }
}
