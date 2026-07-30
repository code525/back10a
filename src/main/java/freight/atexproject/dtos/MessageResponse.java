package freight.atexproject.dtos;

import freight.atexproject.enums.MessageParentType;
import lombok.Builder;

import java.time.LocalDateTime;
import java.util.UUID;

@Builder
public record MessageResponse(
        UUID id,
        MessageParentType parentType,
        UUID parentId,
        UUID supplierId,
        UUID senderId,
        String senderName,
        boolean sentByMe,
        String content,
        String attachmentUrl,
        String attachmentName,
        boolean read,
        LocalDateTime createdAt
) {}