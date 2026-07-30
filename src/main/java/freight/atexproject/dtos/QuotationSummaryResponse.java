package freight.atexproject.dtos;

import freight.atexproject.enums.QuotationStatus;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Builder
public record QuotationSummaryResponse(
        UUID id,
        String referenceNumber,
        String parentType,            // "INQUIRY" or "RFQ"

        UUID parentId,                 // ← à ajouter


        String parentReferenceNumber,
        String parentTitle,

        UUID supplierId,
        String supplierCompanyName,
        QuotationStatus status,
        BigDecimal price,
        String currency,
        BigDecimal availableQuantity,
        Integer deliveryTimeDays,
        Integer validityDays,
        LocalDateTime submittedAt,
        LocalDateTime createdAt
) {}