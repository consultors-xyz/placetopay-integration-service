package ec.placetopay.integration.shared.exception;

public class DuplicateWebhookException extends RuntimeException {
    public DuplicateWebhookException(String requestId) {
        super("Duplicate webhook notification for requestId: " + requestId);
    }
}
