package ec.placetopay.integration.infrastructure.gateway.placetopay.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import ec.placetopay.integration.domain.model.PaymentStatus;

/**
 * DTO que mapea la respuesta de transacción de pago de PlaceToPay.
 * Contiene todos los campos devueltos por el gateway, incluidos
 * los específicos (paymentMethod, franchise, issuerName, etc.).
 * <p>
 * Vive en infrastructure porque sus campos son detalles del gateway,
 * no conceptos del dominio de negocio.
 */
public class PaymentTransactionDto {

    private final String id;
    private final String reference;
    private final String description;
    private final PaymentStatus status;
    private final String authorization;
    private final String receipt;
    private final LocalDateTime paymentDate;
    private final List<TaxDetail> taxes;
    private final List<AmountDetail> details;
    private final BigDecimal totalAmount;
    private final String currency;
    private final String paymentMethod;
    private final String franchise;
    private final String issuerName;
    private final String lastDigits;
    private final Integer installments;

    private PaymentTransactionDto(Builder builder) {
        this.id = builder.id;
        this.reference = builder.reference;
        this.description = builder.description;
        this.status = builder.status;
        this.authorization = builder.authorization;
        this.receipt = builder.receipt;
        this.paymentDate = builder.paymentDate;
        this.taxes = List.copyOf(builder.taxes != null ? builder.taxes : List.of());
        this.details = List.copyOf(builder.details != null ? builder.details : List.of());
        this.totalAmount = builder.totalAmount;
        this.currency = builder.currency;
        this.paymentMethod = builder.paymentMethod;
        this.franchise = builder.franchise;
        this.issuerName = builder.issuerName;
        this.lastDigits = builder.lastDigits;
        this.installments = builder.installments;
    }

    public String getId() { return id; }
    public String getReference() { return reference; }
    public String getDescription() { return description; }
    public PaymentStatus getStatus() { return status; }
    public String getAuthorization() { return authorization; }
    public String getReceipt() { return receipt; }
    public LocalDateTime getPaymentDate() { return paymentDate; }
    public List<TaxDetail> getTaxes() { return taxes; }
    public List<AmountDetail> getDetails() { return details; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public String getCurrency() { return currency; }
    public String getPaymentMethod() { return paymentMethod; }
    public String getFranchise() { return franchise; }
    public String getIssuerName() { return issuerName; }
    public String getLastDigits() { return lastDigits; }
    public Integer getInstallments() { return installments; }
    public boolean isApproved() { return status != null && status.isApproved(); }

    public static Builder builder() { return new Builder(); }

    public record TaxDetail(String kind, BigDecimal amount, BigDecimal base) {}
    public record AmountDetail(String kind, BigDecimal amount) {}

    public static class Builder {
        private String id;
        private String reference;
        private String description;
        private PaymentStatus status;
        private String authorization;
        private String receipt;
        private LocalDateTime paymentDate;
        private List<TaxDetail> taxes;
        private List<AmountDetail> details;
        private BigDecimal totalAmount;
        private String currency;
        private String paymentMethod;
        private String franchise;
        private String issuerName;
        private String lastDigits;
        private Integer installments;

        public Builder id(String id) { this.id = id; return this; }
        public Builder reference(String reference) { this.reference = reference; return this; }
        public Builder description(String description) { this.description = description; return this; }
        public Builder status(PaymentStatus status) { this.status = status; return this; }
        public Builder authorization(String authorization) { this.authorization = authorization; return this; }
        public Builder receipt(String receipt) { this.receipt = receipt; return this; }
        public Builder paymentDate(LocalDateTime paymentDate) { this.paymentDate = paymentDate; return this; }
        public Builder taxes(List<TaxDetail> taxes) { this.taxes = taxes; return this; }
        public Builder details(List<AmountDetail> details) { this.details = details; return this; }
        public Builder totalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; return this; }
        public Builder currency(String currency) { this.currency = currency; return this; }
        public Builder paymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; return this; }
        public Builder franchise(String franchise) { this.franchise = franchise; return this; }
        public Builder issuerName(String issuerName) { this.issuerName = issuerName; return this; }
        public Builder lastDigits(String lastDigits) { this.lastDigits = lastDigits; return this; }
        public Builder installments(Integer installments) { this.installments = installments; return this; }

        public PaymentTransactionDto build() { return new PaymentTransactionDto(this); }
    }
}
