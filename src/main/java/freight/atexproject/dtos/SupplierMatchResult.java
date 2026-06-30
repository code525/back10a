package freight.atexproject.dtos;

import java.util.UUID;

public record SupplierMatchResult(
        UUID supplierId,
        String supplierEmail,
        String companyName,
        double totalScore,
        double businessScore,
        double semanticScore,
        ScoreBreakdown breakdown
) {
    public record ScoreBreakdown(
            double countryScore,
            double incotermScore,
            double certificationScore,
            double quantityScore,
            double categoryScore
    ) {}
}