package ec.placetopay.integration.domain.model;

import java.time.LocalDateTime;
import java.util.Objects;

import ec.placetopay.integration.domain.model.vo.Buyer;
import ec.placetopay.integration.domain.model.vo.Money;

/**
 * Aggregate root del bounded context de Pagos.
 * No conoce PlaceToPay. El status refleja el ciclo de vida del pago.
 */
public class Payment {

    private final String id;
    private final String reference;
    private final String description;
    private final Money amount;
    private final Buyer buyer;
    private PaymentStatus status;
    private final LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private Payment(Builder builder) {
        this.id = Objects.requireNonNull(builder.id, "id is required");
        this.reference = Objects.requireNonNull(builder.reference, "reference is required");
        this.description = Objects.requireNonNull(builder.description, "description is required");
        this.amount = Objects.requireNonNull(builder.amount, "amount is required");
        this.buyer = builder.buyer;
        this.status = builder.status != null ? builder.status : PaymentStatus.PENDING;
        this.createdAt = builder.createdAt != null ? builder.createdAt : LocalDateTime.now();
        this.updatedAt = builder.updatedAt;
    }

    public void updateStatus(PaymentStatus newStatus) {
        this.status = Objects.requireNonNull(newStatus, "status is required");
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isPending() { return status == PaymentStatus.PENDING; }

    // getters
    public String getId()              { return id; }
    public String getReference()       { return reference; }
    public String getDescription()     { return description; }
    public Money getAmount()           { return amount; }
    public Buyer getBuyer()            { return buyer; }
    public String getBuyerEmail()      { return buyer != null ? buyer.email() : null; }
    public PaymentStatus getStatus()   { return status; }
    public LocalDateTime getCreatedAt(){ return createdAt; }
    public LocalDateTime getUpdatedAt(){ return updatedAt; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String id, reference, description;
        private Money amount;
        private Buyer buyer;
        private PaymentStatus status;
        private LocalDateTime createdAt, updatedAt;

        public Builder id(String id)               { this.id = id; return this; }
        public Builder reference(String r)         { this.reference = r; return this; }
        public Builder description(String d)       { this.description = d; return this; }
        public Builder amount(Money a)             { this.amount = a; return this; }
        public Builder buyer(Buyer b)              { this.buyer = b; return this; }
        public Builder status(PaymentStatus s)     { this.status = s; return this; }
        public Builder createdAt(LocalDateTime t)  { this.createdAt = t; return this; }
        public Builder updatedAt(LocalDateTime t)  { this.updatedAt = t; return this; }

        public Payment build() { return new Payment(this); }
    }
}
