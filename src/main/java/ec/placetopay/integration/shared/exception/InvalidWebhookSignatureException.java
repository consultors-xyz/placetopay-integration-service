package ec.placetopay.integration.shared.exception;

public class InvalidWebhookSignatureException extends RuntimeException {
    public InvalidWebhookSignatureException(String requestId) {
        super("Invalid webhook signature for requestId: " + requestId);
    }
}
