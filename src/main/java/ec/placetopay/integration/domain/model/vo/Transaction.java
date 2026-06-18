package ec.placetopay.integration.domain.model.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import ec.placetopay.integration.domain.model.PaymentStatus;

/**
 * Value object que representa una transacción de pago en el dominio.
 * Solo contiene campos de negocio, sin detalles específicos del gateway.
 */
public record Transaction(
        String reference,
        String description,
        PaymentStatus status,
        String authorization,
        String receipt,
        LocalDateTime paymentDate,
        BigDecimal totalAmount,
        String currency) {

    public boolean isApproved() {
        return status != null && status.isApproved();
    }
}
