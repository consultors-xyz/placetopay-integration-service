package ec.placetopay.integration.infrastructure.persistence.repository;

import ec.placetopay.integration.infrastructure.persistence.entity.WebhookNotificationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface JpaWebhookNotificationRepository extends JpaRepository<WebhookNotificationEntity, String> {
}
