package freight.atexproject.dtos;

import freight.atexproject.enums.InquiryStatus;
import freight.atexproject.enums.InquiryType;
import lombok.Builder;

import java.time.LocalDateTime;
import java.util.UUID;

@Builder
public record InquirySummaryResponse(
        UUID id,
        String rfqReferenceNumber,
        String rfqTitle,
        String supplierCompanyName,
        InquiryType type,
        InquiryStatus status,
        String subject,
        Boolean isPublic,
        LocalDateTime answeredAt,
        LocalDateTime createdAt
) {}