package ec.placetopay.integration.domain.model.vo;

public record Buyer(
        String name,
        String surname,
        String email,
        String document,
        String documentType,
        String mobile,
        String address) {
}
