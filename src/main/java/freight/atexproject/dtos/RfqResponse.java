package freight.atexproject.dtos;


import freight.atexproject.enums.RfqPriority;
import freight.atexproject.enums.RfqStatus;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Builder
public record RfqResponse(
        UUID id,
        String referenceNumber,
        String title,
        String description,
        RfqStatus status,
        RfqPriority priority,
        BuyerSummary buyer,
        LocalDateTime submissionDeadline,
        BigDecimal budget,
        String currency,
        String deliveryLocation,
        String termsAndConditions,
        LocalDateTime publishedAt,
        LocalDateTime closedAt,
        List<RfqItemResponse> items,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    @Builder
    public record BuyerSummary(
            UUID id,
            String firstName,
            String lastName,
            String email,
            String companyName
    ) {}
}