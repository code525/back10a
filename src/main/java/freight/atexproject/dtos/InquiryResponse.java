package freight.atexproject.dtos;

import freight.atexproject.enums.InquiryStatus;
import freight.atexproject.enums.InquiryType;
import lombok.Builder;

import java.time.LocalDateTime;
import java.util.UUID;

@Builder
public record InquiryResponse(
        UUID id,
        RfqSummary rfq,
        SupplierSummary supplier,
        InquiryType type,
        InquiryStatus status,
        String subject,
        String question,
        String answer,
        AnsweredBySummary answeredBy,
        LocalDateTime answeredAt,
        Boolean isPublic,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    @Builder
    public record RfqSummary(UUID id, String referenceNumber, String title) {}

    @Builder
    public record SupplierSummary(UUID id, String firstName, String lastName,
                                  String email, String companyName) {}

    @Builder
    public record AnsweredBySummary(UUID id, String firstName, String lastName, String email) {}
}