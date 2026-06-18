package ec.placetopay.integration.infrastructure.persistence.repository;

import ec.placetopay.integration.domain.model.PlaceToPaySession;
import ec.placetopay.integration.domain.repository.PlaceToPaySessionRepository;
import ec.placetopay.integration.infrastructure.persistence.entity.PlaceToPaySessionEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class PlaceToPaySessionRepositoryImpl implements PlaceToPaySessionRepository {
    private final JpaPlaceToPaySessionRepository jpaRepository;

    @Override
    public PlaceToPaySession save(PlaceToPaySession session) {
        return toDomain(jpaRepository.save(toEntity(session)));
    }

    @Override
    public Optional<PlaceToPaySession> findById(String id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<PlaceToPaySession> findByRequestId(Integer requestId) {
        return jpaRepository.findByRequestId(requestId).map(this::toDomain);
    }

    @Override
    public Optional<PlaceToPaySession> findByPaymentId(String paymentId) {
        return jpaRepository.findByPaymentId(paymentId).map(this::toDomain);
    }

    private PlaceToPaySessionEntity toEntity(PlaceToPaySession s) {
        PlaceToPaySessionEntity e = new PlaceToPaySessionEntity();
        e.setId(s.getId());
        e.setPaymentId(s.getPaymentId());
        e.setRequestId(s.getRequestId());
        e.setProcessUrl(s.getProcessUrl());
        e.setRawResponse(s.getRawResponse());
        e.setCreatedAt(s.getCreatedAt());
        return e;
    }

    private PlaceToPaySession toDomain(PlaceToPaySessionEntity e) {
        return PlaceToPaySession.builder()
                .id(e.getId())
                .paymentId(e.getPaymentId())
                .requestId(e.getRequestId())
                .processUrl(e.getProcessUrl())
                .rawResponse(e.getRawResponse())
                .createdAt(e.getCreatedAt())
                .build();
    }
}
