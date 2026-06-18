package ec.placetopay.integration.domain.model.vo;

/**
 * Value object que representa un monto monetario.
 */
public record Money(String currency, Long total) {

    public Money {
        if (currency == null || currency.isBlank()) {
            throw new IllegalArgumentException("Currency is required");
        }
        if (total == null || total < 0) {
            throw new IllegalArgumentException("Total must be non-negative");
        }
    }
}
