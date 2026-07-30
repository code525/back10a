package freight.atexproject.dtos;

import lombok.Builder;

import java.util.UUID;

@Builder
public record SupplierTrustScoreResponse(
        UUID supplierId,
        int overallScore,          // 0-100
        int starRating,            // 1-5
        String label,              // Excellent / Très bon / Bon / Moyen / Faible
        double acceptanceRatePercent,
        Double avgResponseDays,    // null si pas encore de données
        double productApprovalRatePercent,
        long totalQuotationsSubmitted,
        long totalAcceptedQuotations,
        long accountAgeMonths
) {}