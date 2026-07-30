package freight.atexproject.service;

import freight.atexproject.dtos.SupplierTrustScoreResponse;
import freight.atexproject.entity.User;
import freight.atexproject.enums.ProductStatus;
import freight.atexproject.enums.QuotationStatus;
import freight.atexproject.enums.Role;
import freight.atexproject.exceptions.BusinessException;
import freight.atexproject.exceptions.ResourceNotFoundException;
import freight.atexproject.repository.ProductRepository;
import freight.atexproject.repository.QuotationRepository;
import freight.atexproject.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
public class SupplierTrustScoreServiceImpl implements SupplierTrustScoreService {

    // Pondération (somme = 100)
    private static final double W_ACCEPTANCE   = 0.35;
    private static final double W_RESPONSE     = 0.20;
    private static final double W_PRODUCT      = 0.20;
    private static final double W_VOLUME       = 0.15;
    private static final double W_TENURE       = 0.10;

    private final UserRepository userRepository;
    private final QuotationRepository quotationRepository;
    private final ProductRepository productRepository;

    public SupplierTrustScoreServiceImpl(
            UserRepository userRepository,
            QuotationRepository quotationRepository,
            ProductRepository productRepository
    ) {
        this.userRepository = userRepository;
        this.quotationRepository = quotationRepository;
        this.productRepository = productRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public SupplierTrustScoreResponse computeTrustScore(UUID supplierId) {
        User supplier = userRepository.findById(supplierId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", supplierId));

        if (supplier.getRole() != Role.SUPPLIER) {
            throw new BusinessException("Trust score is only available for suppliers");
        }

        // --- 1. Taux d'acceptation ---
        long accepted  = quotationRepository.countBySupplierIdAndStatus(supplierId, QuotationStatus.ACCEPTED);
        long rejected  = quotationRepository.countBySupplierIdAndStatus(supplierId, QuotationStatus.REJECTED);
        long withdrawn = quotationRepository.countBySupplierIdAndStatus(supplierId, QuotationStatus.WITHDRAWN);
        long reviewedTotal = accepted + rejected + withdrawn;
        double acceptanceRate = reviewedTotal > 0 ? (accepted * 100.0 / reviewedTotal) : 50.0; // neutre si pas de données

        // --- 2. Délai de réponse moyen ---
        QuotationRepository.AvgResponseTimeProjection respProjection =
                quotationRepository.findAvgResponseTimeBySupplierRaw(supplierId);
        Double avgResponseDays = (respProjection != null) ? respProjection.getAvgDays() : null;
        double responseScore = (avgResponseDays == null)
                ? 70.0 // neutre si aucune donnée
                : clamp(100.0 - avgResponseDays * 8.0, 0, 100);

        // --- 3. Taux d'approbation produits ---
        long totalProducts    = productRepository.countBySupplierId(supplierId);
        long approvedProducts = productRepository.countBySupplierIdAndStatus(supplierId, ProductStatus.APPROVED);
        double productApprovalRate = totalProducts > 0 ? (approvedProducts * 100.0 / totalProducts) : 50.0;

        // --- 4. Volume / expérience ---
        long totalSubmitted = quotationRepository.countBySupplierIdAndStatusIn(
                supplierId,
                List.of(QuotationStatus.SUBMITTED, QuotationStatus.NEGOTIATING,
                        QuotationStatus.ACCEPTED, QuotationStatus.REJECTED, QuotationStatus.WITHDRAWN)
        );
        double volumeScore = clamp(totalSubmitted * 10.0, 0, 100);// 20 offres soumises = score max

        // --- 5. Ancienneté du compte ---
        long accountAgeMonths = ChronoUnit.MONTHS.between(supplier.getCreatedAt(), LocalDateTime.now());
        double tenureScore = clamp(accountAgeMonths * (100.0 / 24.0), 0, 100); // 24 mois = score max

        // --- Score global pondéré ---
        double overall =
                W_ACCEPTANCE * acceptanceRate +
                        W_RESPONSE   * responseScore +
                        W_PRODUCT    * productApprovalRate +
                        W_VOLUME     * volumeScore +
                        W_TENURE     * tenureScore;

        int overallScore = (int) Math.round(overall);
        int starRating = clampInt((int) Math.round(overall / 20.0), 1, 5);
        String label = resolveLabel(overallScore);

        return SupplierTrustScoreResponse.builder()
                .supplierId(supplierId)
                .overallScore(overallScore)
                .starRating(starRating)
                .label(label)
                .acceptanceRatePercent(Math.round(acceptanceRate * 10.0) / 10.0)
                .avgResponseDays(avgResponseDays != null ? Math.round(avgResponseDays * 10.0) / 10.0 : null)
                .productApprovalRatePercent(Math.round(productApprovalRate * 10.0) / 10.0)
                .totalQuotationsSubmitted(totalSubmitted)
                .totalAcceptedQuotations(accepted)
                .accountAgeMonths(accountAgeMonths)
                .build();
    }

    private String resolveLabel(int score) {
        if (score >= 90) return "Excellent";
        if (score >= 75) return "Très bon";
        if (score >= 60) return "Bon";
        if (score >= 40) return "Moyen";
        return "Faible";
    }

    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private int clampInt(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}