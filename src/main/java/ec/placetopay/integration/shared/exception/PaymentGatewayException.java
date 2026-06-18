package ec.placetopay.integration.shared.exception;

public class PaymentGatewayException extends RuntimeException {
    private final String errorCode;

    public PaymentGatewayException(String message) {
        super(message);
        this.errorCode = null;
    }

    public PaymentGatewayException(String message, String errorCode) {
        super(message);
        this.errorCode = errorCode;
    }

    public PaymentGatewayException(String message, Throwable cause) {
        super(message, cause);
        this.errorCode = null;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
