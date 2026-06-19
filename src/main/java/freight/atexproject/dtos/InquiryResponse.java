package freight.atexproject.dtos;

import freight.atexproject.enums.InquiryStatus;
import freight.atexproject.enums.InquiryType;
import lombok.Builder;

import java.time.LocalDateTime;
import java.util.UUID;

@Builder
public record InquiryResponse(
        UUID id,
        String referenceNumber,
        BuyerSummary buyer,
        ProductSummary product,
        InquiryStatus status,
        String title,
        String description,
        QuotationRequestFormResponse form,
        ValidatedBySummary validatedBy,
        LocalDateTime validatedAt,
        String rejectionReason,
        String adminNotes,
        LocalDateTime forwardedAt,
        LocalDateTime awardedAt,
        LocalDateTime closedAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    @Builder
    public record BuyerSummary(UUID id, String firstName, String lastName,
                               String email, String companyName) {}

    @Builder
    public record ProductSummary(UUID id, String name, String category,
                                 String unitOfMeasure, String supplierCompanyName) {}

    @Builder
    public record ValidatedBySummary(UUID id, String firstName, String lastName, String email) {}
}