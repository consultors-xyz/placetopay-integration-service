package ec.placetopay.integration.application.usecase;

import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;

import ec.placetopay.integration.application.command.CreatePaymentSessionCommand;
import ec.placetopay.integration.domain.gateway.PaymentGateway;
import ec.placetopay.integration.domain.model.Payment;
import ec.placetopay.integration.domain.model.PlaceToPaySession;
import ec.placetopay.integration.domain.model.vo.Buyer;
import ec.placetopay.integration.domain.model.vo.Money;
import ec.placetopay.integration.domain.model.vo.PaymentSessionParams;
import ec.placetopay.integration.domain.model.vo.PaymentSessionResult;
import ec.placetopay.integration.domain.repository.PaymentRepository;
import ec.placetopay.integration.domain.repository.PlaceToPaySessionRepository;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class CreatePaymentSessionUseCase {

    private final PaymentGateway paymentGateway;
    private final PaymentRepository paymentRepository;
    private final PlaceToPaySessionRepository sessionRepository;
    private final ObjectMapper objectMapper;

    public record Result(String paymentId, String requestId, String processUrl) {}

    @SneakyThrows
    public Result execute(CreatePaymentSessionCommand cmd) {

        Buyer buyer = cmd.buyerName() != null
                ? new Buyer(cmd.buyerName(), cmd.buyerSurname(), cmd.buyerEmail(),
                            cmd.buyerDocument(), cmd.buyerDocumentType(), cmd.buyerMobile(), null)
                : null;

        PaymentSessionParams params = new PaymentSessionParams(
                cmd.reference(), cmd.description(), cmd.amountTotal(),
                cmd.currency(), cmd.buyerEmail(), cmd.returnUrl(),
                cmd.ipAddress(), cmd.userAgent(), buyer);

        // 1. Crear sesión en PlaceToPay
        PaymentSessionResult result = paymentGateway.createSession(params);

        // 2. Persistir Payment con status PENDING
        String paymentId = UUID.randomUUID().toString();
        Payment payment = Payment.builder()
                .id(paymentId)
                .reference(cmd.reference())
                .description(cmd.description())
                .amount(new Money(cmd.currency(), cmd.amountTotal()))
                .buyer(buyer)
                .build();
        paymentRepository.save(payment);
        log.info("Payment {} created: reference={}, status=PENDING", paymentId, cmd.reference());

        // 3. Persistir PlaceToPaySession con rawResponse
        String rawResponse = objectMapper.writeValueAsString(
                Map.of("status", Map.of(
                        "status", result.status().name(),
                        "reason", "",
                        "message", result.message(),
                        "date", ""),
                       "requestId", Integer.parseInt(result.requestId()),
                       "processUrl", result.processUrl()));

        PlaceToPaySession session = PlaceToPaySession.builder()
                .id(UUID.randomUUID().toString())
                .paymentId(paymentId)
                .requestId(Integer.parseInt(result.requestId()))
                .processUrl(result.processUrl())
                .rawResponse(rawResponse)
                .build();
        sessionRepository.save(session);
        log.info("PlaceToPaySession {} created: requestId={}", session.getId(), result.requestId());

        return new Result(paymentId, result.requestId(), result.processUrl());
    }
}
