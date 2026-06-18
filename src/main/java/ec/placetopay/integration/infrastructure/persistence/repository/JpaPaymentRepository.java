package ec.placetopay.integration.infrastructure.persistence.repository;

import ec.placetopay.integration.infrastructure.persistence.entity.PaymentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface JpaPaymentRepository extends JpaRepository<PaymentEntity, String> {
    List<PaymentEntity> findByStatusAndCreatedAtBefore(String status, LocalDateTime threshold);

    List<PaymentEntity> findByStatus(String status);
}
