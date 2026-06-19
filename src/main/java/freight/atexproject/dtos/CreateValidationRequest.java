package freight.atexproject.dtos;

import freight.atexproject.enums.ValidationType;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Builder;

import java.time.LocalDateTime;
import java.util.UUID;

@Builder
public record CreateValidationRequest(

        @NotNull(message = "Validation type is required")
        ValidationType type,

        @NotNull(message = "Target ID is required")
        UUID targetId,

        @NotBlank(message = "Target reference is required")
        @Size(max = 255, message = "Target reference must not exceed 255 characters")
        String targetReference,

        @NotBlank(message = "Subject is required")
        @Size(min = 5, max = 255, message = "Subject must be between 5 and 255 characters")
        String subject,

        @Size(max = 5000, message = "Description must not exceed 5000 characters")
        String description,

        @Future(message = "Due date must be in the future")
        LocalDateTime dueDate
) {}