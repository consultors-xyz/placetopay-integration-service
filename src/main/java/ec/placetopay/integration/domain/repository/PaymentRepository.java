package ec.placetopay.integration.domain.repository;

import java.util.List;
import java.util.Optional;

import ec.placetopay.integration.domain.model.Payment;

public interface PaymentRepository {
    Payment save(Payment payment);
    Optional<Payment> findById(String id);
    List<Payment> findPendingOlderThan(int minutes);
    List<Payment> findAllPending();
}
