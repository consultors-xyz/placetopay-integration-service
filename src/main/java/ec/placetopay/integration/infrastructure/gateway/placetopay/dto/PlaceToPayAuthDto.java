package ec.placetopay.integration.infrastructure.gateway.placetopay.dto;

public record PlaceToPayAuthDto(
        String login,
        String tranKey,
        String nonce,
        String seed
) {
}
