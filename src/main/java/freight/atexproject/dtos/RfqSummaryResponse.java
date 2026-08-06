package freight.atexproject.dtos;

import freight.atexproject.enums.RfqPriority;
import freight.atexproject.enums.RfqStatus;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Builder
public record RfqSummaryResponse(
        UUID id,
        String referenceNumber,
        String title,
        RfqStatus status,
        RfqPriority priority,
        String buyerCompanyName,
        String productName,
        String productCategory,
        QuotationRequestFormResponse form,
        LocalDateTime submissionDeadline,
        BigDecimal budget,
        String currency,
        int itemCount,
        LocalDateTime createdAt
) {}
//package freight.atexproject.dtos;
//
//
//import freight.atexproject.enums.RfqPriority;
//import freight.atexproject.enums.RfqStatus;
//import lombok.Builder;
//
//import java.math.BigDecimal;
//import java.time.LocalDateTime;
//import java.util.UUID;
//
//@Builder
//public record RfqSummaryResponse(
//        UUID id,
//        String referenceNumber,
//        String title,
//        RfqStatus status,
//        RfqPriority priority,
//        String buyerCompanyName,
//        String productCategory,
//        LocalDateTime submissionDeadline,
//        BigDecimal budget,
//        String currency,
//        int itemCount,
//        LocalDateTime createdAt
//) {}