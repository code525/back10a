package freight.atexproject.dtos;

import freight.atexproject.enums.RfqStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Builder;

@Builder
public record ValidateRfqRequest(

        @NotNull(message = "Decision is required")
        RfqStatus decision,

        @Size(max = 2000, message = "Rejection reason must not exceed 2000 characters")
        String rejectionReason,

        @Size(max = 2000, message = "Admin notes must not exceed 2000 characters")
        String adminNotes
) {}
