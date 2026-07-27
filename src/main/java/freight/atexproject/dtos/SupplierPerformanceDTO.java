package freight.atexproject.dtos;

import lombok.Builder;

@Builder
public record SupplierPerformanceDTO(
        String supplierId,
        String supplierName,
        long acceptedCount,
        long totalQuotations,
        double acceptanceRatePercent
) {}