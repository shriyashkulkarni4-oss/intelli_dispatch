package com.intellidispatch.repository;

import com.intellidispatch.model.Notification;
import com.intellidispatch.model.NotificationStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    boolean existsByPlatformAndExternalId(String platform, String externalId);

    Optional<Notification> findByPlatformAndExternalId(String platform, String externalId);

    List<Notification> findTop100ByOrderByCreatedAtDesc();

    List<Notification> findByStatusOrderByCreatedAtAsc(NotificationStatus status);

    List<Notification> findByRecipientUserIgnoreCase(String recipientUser);

    long countByStatus(NotificationStatus status);
}
