package ec.placetopay.integration.api.response;

public record CreateSessionResponse(String paymentId,
        String requestId,
        String processUrl) {
}
