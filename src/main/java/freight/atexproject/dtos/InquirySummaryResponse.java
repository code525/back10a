package freight.atexproject.dtos;

import freight.atexproject.enums.InquiryStatus;
import freight.atexproject.enums.InquiryType;
import lombok.Builder;

import java.time.LocalDateTime;
import java.util.UUID;


@Builder
public record InquirySummaryResponse(
        UUID id,
        String referenceNumber,
        String title,
        InquiryStatus status,
        String buyerCompanyName,
        String productName,
        String productCategory,
        LocalDateTime createdAt
) {}