package ec.placetopay.integration.infrastructure.health;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import ec.placetopay.integration.config.PlaceToPayConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Health check que verifica conectividad con el endpoint de PlaceToPay.
 * Reporta DOWN si el servicio externo no responde o devuelve error.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PlaceToPayHealthIndicator implements HealthIndicator {

    private final RestClient restClient;
    private final PlaceToPayConfig config;

    @Override
    public Health health() {
        try {
            var response = restClient.method(HttpMethod.GET)
                    .uri(config.getBaseUrl())
                    .retrieve()
                    .toBodilessEntity();

            if (response.getStatusCode().is2xxSuccessful() || response.getStatusCode() == HttpStatus.NOT_FOUND) {
                return Health.up()
                        .withDetail("endpoint", config.getBaseUrl())
                        .withDetail("status", response.getStatusCode().value())
                        .build();
            }

            return Health.down()
                    .withDetail("endpoint", config.getBaseUrl())
                    .withDetail("status", response.getStatusCode().value())
                    .build();

        } catch (RestClientResponseException e) {
            // 401, 403, etc. significan que el endpoint responde (auth esperada)
            if (e.getStatusCode().is4xxClientError()) {
                return Health.up()
                        .withDetail("endpoint", config.getBaseUrl())
                        .withDetail("status", e.getStatusCode().value())
                        .withDetail("note", "endpoint reachable (auth required)")
                        .build();
            }
            log.warn("PlaceToPay health check failed: {} {}", e.getStatusCode().value(), e.getMessage());
            return Health.down()
                    .withDetail("endpoint", config.getBaseUrl())
                    .withDetail("error", e.getStatusCode().value() + " " + e.getMessage())
                    .build();

        } catch (Exception e) {
            log.error("PlaceToPay health check error: {}", e.getMessage());
            return Health.down()
                    .withDetail("endpoint", config.getBaseUrl())
                    .withDetail("error", e.getMessage())
                    .build();
        }
    }
}
