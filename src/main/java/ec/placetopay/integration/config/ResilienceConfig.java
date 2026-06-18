package ec.placetopay.integration.config;

import java.time.Duration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;

/**
 * Configuración de resiliencia para llamadas HTTP al gateway PlaceToPay.
 * <p>
 * Circuit Breaker: se abre tras 5 fallos en ventana de 30s, espera 20s en half-open.
 * Retry: 3 intentos con backoff exponencial (500ms → 1s → 2s).
 */
@Configuration
public class ResilienceConfig {

    private static final String PLACETOPAY = "placetopay";

    @Bean
    public CircuitBreaker placeToPayCircuitBreaker() {
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                .failureRateThreshold(50)
                .slowCallRateThreshold(50)
                .slowCallDurationThreshold(Duration.ofSeconds(3))
                .minimumNumberOfCalls(5)
                .slidingWindowSize(10)
                .permittedNumberOfCallsInHalfOpenState(3)
                .waitDurationInOpenState(Duration.ofSeconds(20))
                .recordException(e -> true)
                .build();
        return CircuitBreaker.of(PLACETOPAY, config);
    }

    @Bean
    public Retry placeToPayRetry() {
        RetryConfig config = RetryConfig.custom()
                .maxAttempts(3)
                .waitDuration(Duration.ofMillis(500))
                .intervalFunction(attempt -> (long) (500 * Math.pow(2, attempt - 1)))
                .retryOnException(e -> true)
                .build();
        return Retry.of(PLACETOPAY, config);
    }
}
