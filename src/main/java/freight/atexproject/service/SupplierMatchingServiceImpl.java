package freight.atexproject.service;

import freight.atexproject.client.MatchingServiceClient;
import freight.atexproject.dtos.MatchRequest;
import freight.atexproject.dtos.SupplierMatchResult;
import freight.atexproject.dtos.SupplierSemanticScore;
import freight.atexproject.entity.QuotationRequestForm;
import freight.atexproject.entity.Rfq;
import freight.atexproject.entity.SupplierProfile;
import freight.atexproject.exceptions.ResourceNotFoundException;
import freight.atexproject.repository.RfqRepository;
import freight.atexproject.repository.SupplierProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class SupplierMatchingServiceImpl implements SupplierMatchingService {

    private static final double WEIGHT_COUNTRY       = 0.25;
    private static final double WEIGHT_INCOTERM      = 0.20;
    private static final double WEIGHT_CERTIFICATION = 0.20;
    private static final double WEIGHT_QUANTITY      = 0.20;
    private static final double WEIGHT_CATEGORY      = 0.15;
    private static final double WEIGHT_BUSINESS      = 0.50;
    private static final double WEIGHT_SEMANTIC      = 0.50;

    private final RfqRepository             rfqRepository;
    private final SupplierProfileRepository supplierProfileRepository;
    private final MatchingServiceClient matchingServiceClient;

    @Override
    @Transactional(readOnly = true)
    public List<SupplierMatchResult> matchForRfq(UUID rfqId) {
        Rfq rfq = rfqRepository.findById(rfqId)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ", "id", rfqId));

        List<SupplierProfile> allProfiles = supplierProfileRepository.findAll();
        if (allProfiles.isEmpty()) return List.of();

        // 1. Prépare le texte RFQ pour les embeddings
        String rfqText = buildRfqText(rfq);

        // 2. Prépare les textes suppliers
        List<MatchRequest.SupplierInput> supplierInputs = allProfiles.stream()
                .map(p -> new MatchRequest.SupplierInput(
                        p.getSupplier().getId().toString(),
                        buildSupplierText(p)
                ))
                .toList();

        // 3. Appel Python pour les scores sémantiques
        List<SupplierSemanticScore> semanticScores = matchingServiceClient
                .getSemanticScores(new MatchRequest(rfqText, supplierInputs));

        // 4. Map supplierId → semanticScore
        java.util.Map<String, Double> semanticMap = semanticScores.stream()
                .collect(java.util.stream.Collectors.toMap(
                        SupplierSemanticScore::supplierId,
                        SupplierSemanticScore::semanticScore
                ));

        // 5. Fusion scoring métier + sémantique
        return allProfiles.stream()
                .map(profile -> {
                    double semanticScore = semanticMap.getOrDefault(
                            profile.getSupplier().getId().toString(), 0.0
                    );
                    return scoreSupplier(rfq, profile, semanticScore);
                })
                .filter(r -> r.totalScore() > 0)
                .sorted(Comparator.comparingDouble(SupplierMatchResult::totalScore).reversed())
                .toList();
    }

    // ── Construction des textes pour embeddings ──────────────────────

    private String buildRfqText(Rfq rfq) {
        StringBuilder sb = new StringBuilder();
        if (rfq.getTitle() != null)              sb.append(rfq.getTitle()).append(" ");
        if (rfq.getDescription() != null)        sb.append(rfq.getDescription()).append(" ");
        if (rfq.getProductName() != null)        sb.append(rfq.getProductName()).append(" ");
        if (rfq.getProductCategory() != null)    sb.append(rfq.getProductCategory()).append(" ");
        if (rfq.getForm() != null) {
            QuotationRequestForm f = rfq.getForm();
            if (f.getCertifications() != null)   sb.append(f.getCertifications()).append(" ");
            if (f.getDestinationCountry() != null) sb.append(f.getDestinationCountry()).append(" ");
        }
        return sb.toString().trim();
    }

    private String buildSupplierText(SupplierProfile profile) {
        StringBuilder sb = new StringBuilder();
        if (profile.getCompanyName() != null)    sb.append(profile.getCompanyName()).append(" ");
        if (profile.getDescription() != null)    sb.append(profile.getDescription()).append(" ");
        sb.append(String.join(" ", profile.getCategories())).append(" ");
        sb.append(String.join(" ", profile.getCertifications())).append(" ");
        sb.append(String.join(" ", profile.getCountriesServed()));
        return sb.toString().trim();
    }

    // ── Scoring complet ──────────────────────────────────────────────

    private SupplierMatchResult scoreSupplier(Rfq rfq, SupplierProfile profile, double semanticScore) {
        QuotationRequestForm form = rfq.getForm();

        double countryScore       = scoreCountry(form, profile);
        double incotermScore      = scoreIncoterm(form, profile);
        double certificationScore = scoreCertification(form, profile);
        double quantityScore      = scoreQuantity(form, profile);
        double categoryScore      = scoreCategory(rfq, profile);

        double businessScore =
                (countryScore       * WEIGHT_COUNTRY)       +
                        (incotermScore      * WEIGHT_INCOTERM)      +
                        (certificationScore * WEIGHT_CERTIFICATION) +
                        (quantityScore      * WEIGHT_QUANTITY)      +
                        (categoryScore      * WEIGHT_CATEGORY);

        double totalScore = (businessScore * WEIGHT_BUSINESS) + (semanticScore * WEIGHT_SEMANTIC);

        return new SupplierMatchResult(
                profile.getSupplier().getId(),
                profile.getSupplier().getEmail(),
                profile.getCompanyName(),
                Math.round(totalScore * 10000.0) / 100.0,
                Math.round(businessScore * 10000.0) / 100.0,
                Math.round(semanticScore * 10000.0) / 100.0,
                new SupplierMatchResult.ScoreBreakdown(
                        Math.round(countryScore * 100.0) / 100.0,
                        Math.round(incotermScore * 100.0) / 100.0,
                        Math.round(certificationScore * 100.0) / 100.0,
                        Math.round(quantityScore * 100.0) / 100.0,
                        Math.round(categoryScore * 100.0) / 100.0
                )
        );
    }

    private double scoreCountry(QuotationRequestForm form, SupplierProfile profile) {
        if (form == null || form.getDestinationCountry() == null) return 0.5;
        if (profile.getCountriesServed().isEmpty()) return 0.3;
        return profile.getCountriesServed().stream()
                .anyMatch(c -> c.equalsIgnoreCase(form.getDestinationCountry())) ? 1.0 : 0.0;
    }

    private double scoreIncoterm(QuotationRequestForm form, SupplierProfile profile) {
        if (form == null || form.getIncoterms() == null) return 0.5;
        if (profile.getIncotermSupported().isEmpty()) return 0.3;
        String rfqIncoterm = form.getIncoterms().name();
        return profile.getIncotermSupported().stream()
                .anyMatch(i -> i.equalsIgnoreCase(rfqIncoterm)) ? 1.0 : 0.0;
    }

    private double scoreCertification(QuotationRequestForm form, SupplierProfile profile) {
        if (form == null || form.getCertifications() == null
                || form.getCertifications().isBlank()) return 0.5;
        if (profile.getCertifications().isEmpty()) return 0.2;
        String[] required = form.getCertifications().split(",");
        long matched = 0;
        for (String req : required) {
            String trimmed = req.trim();
            if (profile.getCertifications().stream()
                    .anyMatch(c -> c.equalsIgnoreCase(trimmed))) matched++;
        }
        return (double) matched / required.length;
    }

    private double scoreQuantity(QuotationRequestForm form, SupplierProfile profile) {
        if (form == null || form.getQuantity() == null) return 0.5;
        if (profile.getMinQuantity() == null && profile.getMaxQuantity() == null) return 0.3;
        double requested = form.getQuantity().doubleValue();
        boolean aboveMin = profile.getMinQuantity() == null || requested >= profile.getMinQuantity();
        boolean belowMax = profile.getMaxQuantity() == null || requested <= profile.getMaxQuantity();
        if (aboveMin && belowMax) return 1.0;
        if (aboveMin || belowMax) return 0.5;
        return 0.0;
    }

    private double scoreCategory(Rfq rfq, SupplierProfile profile) {
        if (rfq.getProductCategory() == null) return 0.5;
        if (profile.getCategories().isEmpty()) return 0.3;
        return profile.getCategories().stream()
                .anyMatch(c -> c.equalsIgnoreCase(rfq.getProductCategory())) ? 1.0 : 0.0;
    }
}