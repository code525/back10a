package freight.atexproject.service;

import freight.atexproject.dtos.NotificationPayload;
import freight.atexproject.entity.User;
import freight.atexproject.enums.NotificationType;
import java.util.List;
import java.util.UUID;

public interface NotificationService {

    void send(User recipient,
              NotificationType type,
              String message,
              UUID referenceId,
              String referenceType);

    List<NotificationPayload> getUnread(UUID recipientId);

    long countUnread(UUID recipientId);

    void markOneRead(UUID notificationId, UUID recipientId);

    void markAllRead(UUID recipientId);
}