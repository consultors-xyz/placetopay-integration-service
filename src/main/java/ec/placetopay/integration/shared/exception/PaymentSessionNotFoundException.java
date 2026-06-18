package ec.placetopay.integration.shared.exception;

public class PaymentSessionNotFoundException extends RuntimeException {
    private final String requestId;

    public PaymentSessionNotFoundException(String requestId) {
        super("Payment session not found for requestId: " + requestId);
        this.requestId = requestId;
    }

    public String getRequestId() {
        return requestId;
    }
}
