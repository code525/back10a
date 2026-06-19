package freight.atexproject.dtos;

import freight.atexproject.enums.QuotationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Builder;

@Builder
public record ReviewQuotationRequest(

        @NotNull(message = "Decision is required")
        QuotationStatus decision,

        @Size(max = 2000, message = "Rejection reason must not exceed 2000 characters")
        String rejectionReason
) {}