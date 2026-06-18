package ec.placetopay.integration.domain.model;

public enum PaymentStatus {
    PENDING,
    APPROVED,
    APPROVED_PARTIAL,
    PARTIAL_EXPIRED,
    REJECTED,
    FAILED,
    EXPIRED;

    public boolean isFinal() {
        return this == APPROVED || this == REJECTED
                || this == FAILED || this == EXPIRED
                || this == PARTIAL_EXPIRED;
    }

    public boolean isApproved() {
        return this == APPROVED || this == APPROVED_PARTIAL;
    }

    /**
     * Convierte el string de estado que devuelve el gateway PlaceToPay
     * ("OK", "APPROVED", "PENDING"...) en el enum correspondiente.
     */
    public static PaymentStatus fromGatewayStatus(String gatewayStatus) {
        if (gatewayStatus == null) {
            return PENDING;
        }
        return switch (gatewayStatus.toUpperCase()) {
            case "OK", "APPROVED" -> APPROVED;
            case "APPROVED_PARTIAL", "APPROVED PARTIALLY" -> APPROVED_PARTIAL;
            case "PENDING" -> PENDING;
            case "REJECTED" -> REJECTED;
            case "FAILED" -> FAILED;
            case "EXPIRED", "PARTIAL_EXPIRED", "EXPIRED PARTIALLY" -> PARTIAL_EXPIRED;
            default -> PENDING;
        };
    }
}
