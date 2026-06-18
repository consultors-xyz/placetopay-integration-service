package ec.placetopay.integration.infrastructure.persistence.repository;

import ec.placetopay.integration.infrastructure.persistence.entity.PlaceToPaySessionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface JpaPlaceToPaySessionRepository extends JpaRepository<PlaceToPaySessionEntity, String> {
    Optional<PlaceToPaySessionEntity> findByRequestId(Integer requestId);
    Optional<PlaceToPaySessionEntity> findByPaymentId(String paymentId);
}
