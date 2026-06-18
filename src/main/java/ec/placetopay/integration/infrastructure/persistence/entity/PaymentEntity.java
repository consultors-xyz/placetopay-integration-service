package ec.placetopay.integration.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "payment")
public class PaymentEntity {
    @Id
    private String id;
    private String reference;
    private String description;
    private String currency;
    private Long amountTotal;
    private String buyerName;
    private String buyerSurname;
    private String buyerEmail;
    private String buyerDocument;
    private String buyerDocumentType;
    private String buyerMobile;
    private String status;
    @Column(columnDefinition = "TIMESTAMP")
    private LocalDateTime createdAt;
    @Column(columnDefinition = "TIMESTAMP")
    private LocalDateTime updatedAt;

    // getters & setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getReference() { return reference; }
    public void setReference(String r) { this.reference = r; }
    public String getDescription() { return description; }
    public void setDescription(String d) { this.description = d; }
    public String getCurrency() { return currency; }
    public void setCurrency(String c) { this.currency = c; }
    public Long getAmountTotal() { return amountTotal; }
    public void setAmountTotal(Long a) { this.amountTotal = a; }
    public String getBuyerName() { return buyerName; }
    public void setBuyerName(String n) { this.buyerName = n; }
    public String getBuyerSurname() { return buyerSurname; }
    public void setBuyerSurname(String s) { this.buyerSurname = s; }
    public String getBuyerEmail() { return buyerEmail; }
    public void setBuyerEmail(String e) { this.buyerEmail = e; }
    public String getBuyerDocument() { return buyerDocument; }
    public void setBuyerDocument(String d) { this.buyerDocument = d; }
    public String getBuyerDocumentType() { return buyerDocumentType; }
    public void setBuyerDocumentType(String t) { this.buyerDocumentType = t; }
    public String getBuyerMobile() { return buyerMobile; }
    public void setBuyerMobile(String m) { this.buyerMobile = m; }
    public String getStatus() { return status; }
    public void setStatus(String s) { this.status = s; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime t) { this.createdAt = t; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime t) { this.updatedAt = t; }
}
