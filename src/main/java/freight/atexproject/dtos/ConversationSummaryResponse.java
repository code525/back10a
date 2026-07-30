package freight.atexproject.dtos;

import freight.atexproject.enums.MessageParentType;
import lombok.Builder;

import java.time.LocalDateTime;
import java.util.UUID;

@Builder
public record ConversationSummaryResponse(
        MessageParentType parentType,
        UUID parentId,
        String parentTitle,
        String parentReferenceNumber,
        UUID supplierId,
        String otherPartyName,      // nom de l'autre participant (buyer voit le supplier, et vice-versa)
        String companyName,
        String lastMessagePreview,
        LocalDateTime lastMessageAt,
        long unreadCount
) {}