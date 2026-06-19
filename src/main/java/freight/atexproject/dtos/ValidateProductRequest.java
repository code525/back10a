package freight.atexproject.dtos;

import freight.atexproject.enums.ProductStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Builder;

@Builder
public record ValidateProductRequest(

        @NotNull(message = "Decision is required")
        ProductStatus decision,

        @Size(max = 2000, message = "Rejection reason must not exceed 2000 characters")
        String rejectionReason
) {}