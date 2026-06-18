package ec.placetopay.integration.infrastructure.persistence.repository;

import ec.placetopay.integration.domain.model.Payment;
import ec.placetopay.integration.domain.model.PaymentStatus;
import ec.placetopay.integration.domain.model.vo.Buyer;
import ec.placetopay.integration.domain.model.vo.Money;
import ec.placetopay.integration.domain.repository.PaymentRepository;
import ec.placetopay.integration.infrastructure.persistence.entity.PaymentEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class PaymentRepositoryImpl implements PaymentRepository {
    private final JpaPaymentRepository jpaRepository;

    @Override
    public Payment save(Payment payment) {
        return toDomain(jpaRepository.save(toEntity(payment)));
    }

    @Override
    public Optional<Payment> findById(String id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public List<Payment> findPendingOlderThan(int minutes) {
        LocalDateTime threshold = LocalDateTime.now().minusMinutes(minutes);
        return jpaRepository.findByStatusAndCreatedAtBefore("PENDING", threshold)
                .stream().map(this::toDomain).toList();
    }

    @Override
    public List<Payment> findAllPending() {
        return jpaRepository.findByStatus("PENDING")
                .stream().map(this::toDomain).toList();
    }

    private PaymentEntity toEntity(Payment p) {
        PaymentEntity e = new PaymentEntity();
        e.setId(p.getId());
        e.setReference(p.getReference());
        e.setDescription(p.getDescription());
        e.setCurrency(p.getAmount().currency());
        e.setAmountTotal(p.getAmount().total());
        if (p.getBuyer() != null) {
            e.setBuyerName(p.getBuyer().name());
            e.setBuyerSurname(p.getBuyer().surname());
            e.setBuyerEmail(p.getBuyer().email());
            e.setBuyerDocument(p.getBuyer().document());
            e.setBuyerDocumentType(p.getBuyer().documentType());
            e.setBuyerMobile(p.getBuyer().mobile());
        }
        e.setStatus(p.getStatus().name());
        e.setCreatedAt(p.getCreatedAt());
        e.setUpdatedAt(p.getUpdatedAt());
        return e;
    }

    private Payment toDomain(PaymentEntity e) {
        Buyer buyer = e.getBuyerName() != null
                ? new Buyer(e.getBuyerName(), e.getBuyerSurname(), e.getBuyerEmail(),
                            e.getBuyerDocument(), e.getBuyerDocumentType(), e.getBuyerMobile(), null)
                : null;
        return Payment.builder()
                .id(e.getId())
                .reference(e.getReference())
                .description(e.getDescription())
                .amount(new Money(e.getCurrency(), e.getAmountTotal()))
                .buyer(buyer)
                .status(PaymentStatus.valueOf(e.getStatus()))
                .createdAt(e.getCreatedAt())
                .updatedAt(e.getUpdatedAt())
                .build();
    }
}
