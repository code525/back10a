package freight.atexproject.dtos;

import freight.atexproject.enums.ValidationType;
import freight.atexproject.enums.ValidationStatus;
import lombok.Builder;

import java.time.LocalDateTime;
import java.util.UUID;

@Builder
public record ValidationSummaryResponse(
        UUID id,
        ValidationType type,
        ValidationStatus status,
        UUID targetId,
        String targetReference,
        String subject,
        String requesterEmail,
        String validatorEmail,
        LocalDateTime dueDate,
        LocalDateTime validatedAt,
        LocalDateTime createdAt
) {}