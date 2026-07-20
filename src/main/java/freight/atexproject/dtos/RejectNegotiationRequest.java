package freight.atexproject.dtos;

import jakarta.validation.constraints.Size;
import lombok.Builder;

@Builder
public record RejectNegotiationRequest(
        @Size(max = 1000, message = "Reason must not exceed 1000 characters")
        String reason
) {}