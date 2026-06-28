package freight.atexproject.service;

import freight.atexproject.dtos.NotificationPayload;
import freight.atexproject.entity.Notification;
import freight.atexproject.entity.User;
import freight.atexproject.enums.NotificationType;
import freight.atexproject.exceptions.BusinessException;
import freight.atexproject.exceptions.ResourceNotFoundException;
import freight.atexproject.repository.NotificationRepository;
import freight.atexproject.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;

    @Override
    public void send(User recipient, NotificationType type, String message,
                     UUID referenceId, String referenceType) {

        Notification notification = new Notification();
        notification.setRecipient(recipient);
        notification.setType(type);
        notification.setMessage(message);
        notification.setReferenceId(referenceId);
        notification.setReferenceType(referenceType);
        notification.setRead(false);

        Notification saved = notificationRepository.save(notification);

        NotificationPayload payload = new NotificationPayload(
                saved.getId(),
                saved.getType(),
                saved.getMessage(),
                saved.getReferenceId(),
                saved.getReferenceType(),
                saved.getCreatedAt()
        );

        log.info("Sending WS notification to: {}", recipient.getEmail());
        messagingTemplate.convertAndSendToUser(
                recipient.getEmail(),
                "/queue/notifications",
                payload
        );

        log.info("Notification sent to user {}: {}", recipient.getId(), type);
    }

    @Override
    public List<NotificationPayload> getUnread(UUID recipientId) {
        return notificationRepository
                .findByRecipientIdAndReadFalseOrderByCreatedAtDesc(recipientId)
                .stream()
                .map(n -> new NotificationPayload(
                        n.getId(),
                        n.getType(),
                        n.getMessage(),
                        n.getReferenceId(),
                        n.getReferenceType(),
                        n.getCreatedAt()
                ))
                .toList();
    }

    @Override
    public long countUnread(UUID recipientId) {
        return notificationRepository.countByRecipientIdAndReadFalse(recipientId);
    }

    @Override
    @Transactional
    public void markOneRead(UUID notificationId, UUID recipientId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", "id", notificationId));

        if (!notification.getRecipient().getId().equals(recipientId)) {
            throw new BusinessException("Access denied: notification does not belong to you");
        }

        notification.setRead(true);
    }

    @Override
    @Transactional
    public void markAllRead(UUID recipientId) {
        notificationRepository
                .findByRecipientIdAndReadFalseOrderByCreatedAtDesc(recipientId)
                .forEach(n -> n.setRead(true));
    }
}