package freight.atexproject.dtos;

import freight.atexproject.enums.QuotationStatus;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Builder
public record QuotationResponse(
        UUID id,
        String referenceNumber,
        ParentSummary inquiry,
        ParentSummary rfq,
        SupplierSummary supplier,
        QuotationStatus status,
        BigDecimal price,
        String currency,
        BigDecimal availableQuantity,
        Integer deliveryTimeDays,
        Integer validityDays,
        String paymentConditions,
        String notes,
        String rejectionReason,
        ReviewerSummary reviewedBy,
        LocalDateTime submittedAt,
        LocalDateTime reviewedAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    @Builder
    public record ParentSummary(UUID id, String referenceNumber, String title) {}

    @Builder
    public record SupplierSummary(UUID id, String firstName, String lastName,
                                  String email, String companyName) {}

    @Builder
    public record ReviewerSummary(UUID id, String firstName, String lastName, String email) {}
}