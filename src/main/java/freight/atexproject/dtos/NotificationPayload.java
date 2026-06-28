package freight.atexproject.dtos;

import freight.atexproject.enums.NotificationType;

import java.time.LocalDateTime;
import java.util.UUID;

public record NotificationPayload(
        UUID id,
        NotificationType type,
        String message,
        UUID referenceId,
        String referenceType,
        LocalDateTime createdAt
) {}