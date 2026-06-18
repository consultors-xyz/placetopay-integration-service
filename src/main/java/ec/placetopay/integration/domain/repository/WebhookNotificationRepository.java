package ec.placetopay.integration.domain.repository;

import java.util.List;
import java.util.Optional;

import ec.placetopay.integration.domain.model.WebhookNotification;

public interface WebhookNotificationRepository {
    WebhookNotification save(WebhookNotification notification);
    Optional<WebhookNotification> findById(String id);
    List<WebhookNotification> findAll();
}
