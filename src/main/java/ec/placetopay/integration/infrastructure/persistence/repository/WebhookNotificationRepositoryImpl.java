package ec.placetopay.integration.infrastructure.persistence.repository;

import ec.placetopay.integration.domain.model.WebhookNotification;
import ec.placetopay.integration.domain.repository.WebhookNotificationRepository;
import ec.placetopay.integration.infrastructure.persistence.entity.WebhookNotificationEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class WebhookNotificationRepositoryImpl implements WebhookNotificationRepository {
    private final JpaWebhookNotificationRepository jpaRepository;

    @Override
    public WebhookNotification save(WebhookNotification n) {
        return toDomain(jpaRepository.save(toEntity(n)));
    }

    @Override
    public Optional<WebhookNotification> findById(String id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public List<WebhookNotification> findAll() {
        return jpaRepository.findAll().stream().map(this::toDomain).toList();
    }

    private WebhookNotificationEntity toEntity(WebhookNotification n) {
        WebhookNotificationEntity e = new WebhookNotificationEntity();
        e.setId(n.getId());
        e.setRequestId(n.getRequestId());
        e.setSignature(n.getSignature());
        e.setSigned(n.isSigned());
        e.setRawRequest(n.getRawRequest());
        e.setRawResponse(n.getRawResponse());
        e.setReceivedAt(n.getReceivedAt());
        return e;
    }

    private WebhookNotification toDomain(WebhookNotificationEntity e) {
        return WebhookNotification.builder()
                .id(e.getId())
                .requestId(e.getRequestId())
                .signature(e.getSignature())
                .signed(e.isSigned())
                .rawRequest(e.getRawRequest())
                .rawResponse(e.getRawResponse())
                .receivedAt(e.getReceivedAt())
                .build();
    }
}
