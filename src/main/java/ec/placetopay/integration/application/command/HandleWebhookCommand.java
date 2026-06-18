package ec.placetopay.integration.application.command;

public record HandleWebhookCommand(
        String requestId,
        String reference,
        String status,
        String reason,
        String message,
        String date,
        String signature) {
}
