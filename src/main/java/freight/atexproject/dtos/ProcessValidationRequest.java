package freight.atexproject.dtos;

import freight.atexproject.enums.ValidationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Builder;

@Builder
public record ProcessValidationRequest(

        @NotNull(message = "Decision is required")
        ValidationStatus decision,

        @Size(max = 5000, message = "Admin notes must not exceed 5000 characters")
        String adminNotes,

        @Size(max = 5000, message = "Revision instructions must not exceed 5000 characters")
        String revisionInstructions
) {}