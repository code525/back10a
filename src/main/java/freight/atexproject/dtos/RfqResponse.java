package freight.atexproject.dtos;


import freight.atexproject.enums.RfqPriority;
import freight.atexproject.enums.RfqStatus;
import lombok.Builder;
import java.time.LocalDateTime;
import java.util.UUID;

@Builder
public record RfqResponse(
        UUID id,
        String referenceNumber,
        BuyerSummary buyer,
        RfqStatus status,
        RfqPriority priority,
        String title,
        String description,
        String productName,
        String productCategory,
        String productSpecifications,
        QuotationRequestFormResponse form,
        ValidatedBySummary validatedBy,
        LocalDateTime validatedAt,
        String rejectionReason,
        String adminNotes,
        LocalDateTime publishedAt,
        LocalDateTime awardedAt,
        LocalDateTime closedAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    @Builder
    public record BuyerSummary(UUID id, String firstName, String lastName,
                               String email, String companyName) {}

    @Builder
    public record ValidatedBySummary(UUID id, String firstName, String lastName, String email) {}
}