package ec.placetopay.integration.domain.repository;

import java.util.Optional;

import ec.placetopay.integration.domain.model.PlaceToPaySession;

public interface PlaceToPaySessionRepository {
    PlaceToPaySession save(PlaceToPaySession session);
    Optional<PlaceToPaySession> findById(String id);
    Optional<PlaceToPaySession> findByRequestId(Integer requestId);
    Optional<PlaceToPaySession> findByPaymentId(String paymentId);
}
