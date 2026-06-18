package ec.placetopay.integration.infrastructure.gateway.placetopay;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import ec.placetopay.integration.config.PlaceToPayConfig;
import ec.placetopay.integration.domain.gateway.PaymentGateway;
import ec.placetopay.integration.domain.model.PaymentStatus;
import ec.placetopay.integration.domain.model.vo.Buyer;
import ec.placetopay.integration.domain.model.vo.PaymentSessionParams;
import ec.placetopay.integration.domain.model.vo.PaymentSessionQueryResult;
import ec.placetopay.integration.domain.model.vo.PaymentSessionResult;
import ec.placetopay.integration.domain.model.vo.Transaction;
import ec.placetopay.integration.infrastructure.gateway.placetopay.dto.PaymentTransactionDto;
import ec.placetopay.integration.infrastructure.gateway.placetopay.dto.PlaceToPayAuthDto;
import ec.placetopay.integration.infrastructure.gateway.placetopay.dto.PlaceToPaySessionRequest;
import ec.placetopay.integration.infrastructure.gateway.placetopay.dto.PlaceToPaySessionResponse;
import ec.placetopay.integration.shared.exception.PaymentGatewayException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.retry.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class PlaceToPayHttpGateway implements PaymentGateway {

    private static final DateTimeFormatter PLACETOPAY_DATETIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX");
    private static final String LOCALE = "es_EC";

    private final RestClient restClient;
    private final PlaceToPayAuthBuilder authBuilder;
    private final PlaceToPayConfig config;
    private final ObjectMapper objectMapper;
    private final CircuitBreaker circuitBreaker;
    private final Retry retry;

    // ── API pública ──────────────────────────────────────────────────

    @Override
    public PaymentSessionResult createSession(PaymentSessionParams params) {
        return executeWithAuth(
                "/api/session",
                auth -> buildSessionBody(auth, params),
                "createSession");
    }

    @Override
    public PaymentSessionQueryResult querySession(Integer requestId) {
        return executeWithAuth(
                "/api/session/" + requestId,
                auth -> Map.of("auth", auth),
                "querySession");
    }

    // ── template HTTP ───────────────────────────────────────────────

    /**
     * Template method: autentica → serializa → POST → maneja errores → mapea respuesta.
     * {@code bodyBuilder} recibe el DTO de autenticación y devuelve el payload del POST.
     */
    private <T> T executeWithAuth(
            String path,
            Function<PlaceToPayAuthDto, Object> bodyBuilder,
            String operationName) {

        PlaceToPayAuthDto auth = authBuilder.build(config.getLogin(), config.getSecretKey());
        String url = config.getBaseUrl() + path;
        Object body = bodyBuilder.apply(auth);

        logAuth(operationName, url, auth, body);

        Supplier<PlaceToPaySessionResponse> httpCall = () -> {
            try {
                return restClient.post()
                        .uri(url)
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .body(PlaceToPaySessionResponse.class);
            } catch (RestClientResponseException e) {
                throw new PaymentGatewayException(
                        "Failed to " + operationName + ": " + formatHttpError(e.getStatusCode().value(), e.getResponseBodyAsString()), e);
            }
        };

        Supplier<PlaceToPaySessionResponse> resilientCall =
                Retry.decorateSupplier(retry,
                    CircuitBreaker.decorateSupplier(circuitBreaker, httpCall));

        try {
            PlaceToPaySessionResponse response = resilientCall.get();

            if (response == null) {
                throw new PaymentGatewayException("PlacetoPay returned empty response for " + operationName);
            }

            @SuppressWarnings("unchecked")
            T result = operationName.equals("createSession")
                    ? (T) toSessionResult(response)
                    : (T) toQueryResult(response);
            return result;

        } catch (PaymentGatewayException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error in {}: {}", operationName, e.getMessage());
            throw new PaymentGatewayException("Failed to " + operationName + ": " + e.getMessage(), e);
        }
    }

    // ── construcción de requests ────────────────────────────────────

    private PlaceToPaySessionRequest buildSessionBody(
            PlaceToPayAuthDto auth, PaymentSessionParams params) {

        return new PlaceToPaySessionRequest(
                auth,
                toPaymentDto(params),
                buildSessionExpiration(),
                params.returnUrl(),
                params.ipAddress(),
                params.userAgent(),
                LOCALE,
                toBuyerDto(params.buyer()),
                null, null, null, null);
    }

    private PlaceToPaySessionRequest.PaymentDto toPaymentDto(PaymentSessionParams params) {
        return new PlaceToPaySessionRequest.PaymentDto(
                params.reference(),
                params.description(),
                new PlaceToPaySessionRequest.AmountDto(params.currency(), params.amountTotal()));
    }

    private String buildSessionExpiration() {
        return ZonedDateTime.now()
                .plusMinutes(config.getSessionExpirationMinutes())
                .format(PLACETOPAY_DATETIME);
    }

    private PlaceToPaySessionRequest.BuyerDto toBuyerDto(Buyer buyer) {
        return Optional.ofNullable(buyer)
                .map(b -> new PlaceToPaySessionRequest.BuyerDto(
                        b.name(), b.surname(), b.email(),
                        b.document(), b.documentType(), b.mobile()))
                .orElse(null);
    }

    // ── mapeo de respuestas ─────────────────────────────────────────

    private PaymentSessionResult toSessionResult(PlaceToPaySessionResponse response) {
        PaymentStatus status = mapStatus(response.status().status());
        return new PaymentSessionResult(
                String.valueOf(response.requestId()),
                response.processUrl(),
                status,
                response.status().message());
    }

    private PaymentSessionQueryResult toQueryResult(PlaceToPaySessionResponse response) {
        PaymentStatus status = mapStatus(response.status().status());
        List<Transaction> transactions = Optional.ofNullable(response.payment())
                .stream()
                .flatMap(List::stream)
                .map(this::toDomainTransaction)
                .toList();
        return new PaymentSessionQueryResult(
                response.requestId(),
                status,
                response.status().reason(),
                response.status().message(),
                response.status().date(),
                transactions);
    }

    // ── mapeo PaymentDto → Transaction (dominio) ─────────────────────

    private Transaction toDomainTransaction(PlaceToPaySessionResponse.PaymentDto dto) {
        var amount = Optional.ofNullable(dto.amount());
        return new Transaction(
                dto.reference(),
                dto.description(),
                Optional.ofNullable(dto.status())
                        .map(s -> mapStatus(s.status()))
                        .orElse(null),
                dto.authorization(),
                dto.receipt(),
                parsePaymentDate(dto.paymentDate()).orElse(null),
                amount.map(PlaceToPaySessionResponse.AmountDto::total).orElse(BigDecimal.ZERO),
                amount.map(PlaceToPaySessionResponse.AmountDto::currency).orElse(null));
    }

    // ── mapeo PaymentDto → PaymentTransactionDto (infra, todos los campos) ──

    PaymentTransactionDto toTransactionDto(PlaceToPaySessionResponse.PaymentDto dto) {
        var amount = Optional.ofNullable(dto.amount());

        return PaymentTransactionDto.builder()
                .id(dto.reference())
                .reference(dto.reference())
                .description(dto.description())
                .status(Optional.ofNullable(dto.status())
                        .map(s -> mapStatus(s.status()))
                        .orElse(null))
                .authorization(dto.authorization())
                .receipt(dto.receipt())
                .paymentDate(parsePaymentDate(dto.paymentDate()).orElse(null))
                .totalAmount(amount.map(PlaceToPaySessionResponse.AmountDto::total).orElse(BigDecimal.ZERO))
                .currency(amount.map(PlaceToPaySessionResponse.AmountDto::currency).orElse(null))
                .taxes(amount.map(PlaceToPaySessionResponse.AmountDto::taxes)
                        .map(this::mapTaxes).orElse(List.of()))
                .details(amount.map(PlaceToPaySessionResponse.AmountDto::details)
                        .map(this::mapDetails).orElse(List.of()))
                .paymentMethod(dto.paymentMethod())
                .franchise(dto.franchise())
                .issuerName(dto.issuerName())
                .lastDigits(dto.lastDigits())
                .installments(dto.installments())
                .build();
    }

    private List<PaymentTransactionDto.TaxDetail> mapTaxes(
            List<PlaceToPaySessionResponse.TaxDto> taxes) {
        return taxes == null ? List.of()
                : taxes.stream()
                        .map(t -> new PaymentTransactionDto.TaxDetail(t.kind(), t.amount(), t.base()))
                        .toList();
    }

    private List<PaymentTransactionDto.AmountDetail> mapDetails(
            List<PlaceToPaySessionResponse.DetailDto> details) {
        return details == null ? List.of()
                : details.stream()
                        .map(d -> new PaymentTransactionDto.AmountDetail(d.kind(), d.amount()))
                        .toList();
    }

    private Optional<LocalDateTime> parsePaymentDate(String paymentDate) {
        return Optional.ofNullable(paymentDate)
                .filter(s -> !s.isBlank())
                .flatMap(s -> {
                    try {
                        return Optional.of(LocalDateTime.parse(s, DateTimeFormatter.ISO_OFFSET_DATE_TIME));
                    } catch (Exception e) {
                        log.warn("Could not parse payment date: {}", s);
                        return Optional.empty();
                    }
                });
    }

    // ── status mapping ──────────────────────────────────────────────

    private PaymentStatus mapStatus(String status) {
        return PaymentStatus.fromGatewayStatus(status);
    }

    // ── error handling ──────────────────────────────────────────────

    private String formatHttpError(int statusCode, String body) {
        return Optional.ofNullable(body)
                .filter(b -> !b.isBlank())
                .flatMap(this::extractStatusMessage)
                .map(msg -> String.format("%d %s", statusCode, msg))
                .orElseGet(() -> statusCode + " Error de pasarela de pago");
    }

    private Optional<String> extractStatusMessage(String body) {
        try {
            var node = objectMapper.readTree(body);
            if (node.has("status")) {
                String reason = node.get("status").path("reason").asText("");
                String message = node.get("status").path("message").asText("");
                if (!reason.isEmpty() || !message.isEmpty()) {
                    return Optional.of(String.format("[%s] - %s", reason, message));
                }
            }
        } catch (Exception ignored) {
            // payload no JSON o estructura no esperada
        }
        return Optional.of("- " + body);
    }

    // ── logging ─────────────────────────────────────────────────────

    private void logAuth(String operation, String url, PlaceToPayAuthDto auth, Object body) {
        if (!log.isDebugEnabled()) {
            return;
        }
        log.debug("[{}] POST {} | auth: login={}, seed={}, nonce={}, tranKey={}",
                operation, url, auth.login(), auth.seed(), auth.nonce(), auth.tranKey());
        try {
            log.debug("[{}] Body:\n{}",
                    operation, objectMapper.writerWithDefaultPrettyPrinter()
                            .writeValueAsString(body));
        } catch (JsonProcessingException ex) {
            log.debug("[{}] Body serialization error: {}", operation, ex.getMessage());
        }
    }
}
