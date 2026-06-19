package freight.atexproject.dtos;


import freight.atexproject.enums.ValidationType;
import freight.atexproject.enums.ValidationStatus;
import lombok.Builder;

import java.time.LocalDateTime;
import java.util.UUID;

@Builder
public record ValidationResponse(
        UUID id,
        ValidationType type,
        ValidationStatus status,
        UUID targetId,
        String targetReference,
        UserSummary requester,
        UserSummary validator,
        String subject,
        String description,
        String adminNotes,
        String revisionInstructions,
        LocalDateTime validatedAt,
        LocalDateTime dueDate,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    @Builder
    public record UserSummary(UUID id, String firstName, String lastName, String email) {}
}