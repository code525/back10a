package freight.atexproject.service;

import freight.atexproject.dtos.AdminDashboardStatsResponse;
import freight.atexproject.dtos.BuyerDashboardStatsResponse;
import freight.atexproject.dtos.NegotiationTrendDTO;
import freight.atexproject.dtos.SupplierDashboardStatsResponse;
import freight.atexproject.entity.User;
import freight.atexproject.enums.*;
import freight.atexproject.exceptions.ResourceNotFoundException;
import freight.atexproject.repository.InquiryRepository;
import freight.atexproject.repository.ProductRepository;
import freight.atexproject.repository.QuotationRepository;
import freight.atexproject.repository.RfqRepository;
import freight.atexproject.repository.RfqSpecification;
import freight.atexproject.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import freight.atexproject.dtos.*;


@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final ProductRepository productRepository;
    private final RfqRepository rfqRepository;
    private final InquiryRepository inquiryRepository;
    private final QuotationRepository quotationRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    @Override
    @Transactional(readOnly = true)
    public AdminDashboardStatsResponse getAdminStats() {
        return AdminDashboardStatsResponse.builder()
                .totalProducts(productRepository.count())
                .totalRfqs(rfqRepository.count())
                .totalInquiries(inquiryRepository.count())
                .totalQuotations(quotationRepository.count())
                .totalUsers(userRepository.count())
                .productsByStatus(productRepository.countGroupByStatus())
                .rfqsByStatus(rfqRepository.countGroupByStatus())
                .inquiriesByStatus(inquiryRepository.countGroupByStatus())
                .quotationsByStatus(quotationRepository.countGroupByStatus())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public BuyerDashboardStatsResponse getBuyerStats(String buyerEmail) {
        User buyer = loadUser(buyerEmail);

        return BuyerDashboardStatsResponse.builder()
                .myRfqsByStatus(rfqRepository.countGroupByStatusForBuyer(buyer.getId()))
                .myInquiriesByStatus(inquiryRepository.countGroupByStatusForBuyer(buyer.getId()))
                .totalQuotationsReceived(quotationRepository.countReceivedForBuyer(buyer.getId()))
                .unreadNotifications(notificationService.countUnread(buyer.getId()))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public SupplierDashboardStatsResponse getSupplierStats(String supplierEmail) {
        User supplier = loadUser(supplierEmail);

        // Réutilise la même Specification que RfqServiceImpl.findPublished(),
        // pour rester cohérent avec la logique de ciblage (targetedSuppliers).
        long publishedAvailable = rfqRepository.count(RfqSpecification.forSupplier(supplier.getId()));

        // Réutilise la méthode déjà existante dans InquiryRepository
        // (utilisée par InquiryServiceImpl.findForwardedToMe) plutôt que
        // de dupliquer la requête. On ne prend qu'1 élément, seul le total nous intéresse.
        long forwardedInquiries = inquiryRepository
                .findForwardedToSupplier(supplier.getId(), PageRequest.of(0, 1))
                .getTotalElements();

        return SupplierDashboardStatsResponse.builder()
                .myProductsByStatus(productRepository.countGroupByStatusForSupplier(supplier.getId()))
                .myQuotationsByStatus(quotationRepository.countGroupByStatusForSupplier(supplier.getId()))
                .publishedRfqsAvailable(publishedAvailable)
                .inquiriesForwardedToMe(forwardedInquiries)
                .unreadNotifications(notificationService.countUnread(supplier.getId()))
                .build();
    }

    private User loadUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
    }



    @Override
    @Transactional(readOnly = true)
    public DashboardOverviewResponse getOverview() {
        return DashboardOverviewResponse.builder()
                .totalRfqs(rfqRepository.count())
                .totalInquiries(inquiryRepository.count())
                .totalQuotations(quotationRepository.count())
                .totalProducts(productRepository.count())
                .totalBuyers(userRepository.countByRole(Role.BUYER))
                .totalSuppliers(userRepository.countByRole(Role.SUPPLIER))
                .pendingProductValidations(productRepository.countByStatus(ProductStatus.PENDING_VALIDATION))
                .pendingRfqValidations(rfqRepository.countByStatus(RfqStatus.SUBMITTED))
                .pendingInquiryValidations(inquiryRepository.countByStatus(InquiryStatus.SUBMITTED))
                .financialVolumeByCurrency(getFinancialVolume())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<MonthCountDTO> getRequestsPerMonth() {
        // Fusionne RFQs + Inquiries par mois (une "requête" = une demande de devis, peu importe le type)
        Map<String, Long> merged = new LinkedHashMap<>();

        for (Object[] row : rfqRepository.countRfqsByMonthRaw()) {
            merged.merge((String) row[0], ((Number) row[1]).longValue(), Long::sum);
        }
        for (Object[] row : inquiryRepository.countInquiriesByMonthRaw()) {
            merged.merge((String) row[0], ((Number) row[1]).longValue(), Long::sum);
        }

        List<MonthCountDTO> result = new ArrayList<>();
        merged.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(e -> result.add(MonthCountDTO.builder().month(e.getKey()).count(e.getValue()).build()));
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public AcceptanceRateDTO getAcceptanceRate() {
        long accepted  = quotationRepository.countByStatus(QuotationStatus.ACCEPTED);
        long rejected  = quotationRepository.countByStatus(QuotationStatus.REJECTED);
        long withdrawn = quotationRepository.countByStatus(QuotationStatus.WITHDRAWN);

        long total = accepted + rejected + withdrawn;
        double rate = total > 0 ? (accepted * 100.0 / total) : 0.0;

        return AcceptanceRateDTO.builder()
                .accepted(accepted)
                .rejected(rejected)
                .withdrawn(withdrawn)
                .acceptanceRatePercent(Math.round(rate * 10.0) / 10.0)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public AvgResponseTimeDTO getAvgResponseTime() {
        AvgResponseTimeProjection projection = quotationRepository.findAvgResponseTimeRaw();
        if (projection == null || projection.getAvgDays() == null) {
            return AvgResponseTimeDTO.builder().avgResponseDays(0).sampleSize(0).build();
        }
        return AvgResponseTimeDTO.builder()
                .avgResponseDays(Math.round(projection.getAvgDays() * 10.0) / 10.0)
                .sampleSize(projection.getSampleSize())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SupplierPerformanceDTO> getTopSuppliers(int limit) {
        List<Object[]> raw = quotationRepository.findSupplierPerformanceRaw(PageRequest.of(0, limit));
        List<SupplierPerformanceDTO> result = new ArrayList<>();
        for (Object[] row : raw) {
            String id = row[0].toString();
            String companyName = (String) row[1];
            String firstName = (String) row[2];
            String lastName = (String) row[3];
            long accepted = ((Number) row[4]).longValue();
            long total = ((Number) row[5]).longValue();
            double rate = total > 0 ? Math.round((accepted * 1000.0 / total)) / 10.0 : 0.0;

            String displayName = (companyName != null && !companyName.isBlank())
                    ? companyName
                    : (firstName + " " + lastName).trim();

            result.add(SupplierPerformanceDTO.builder()
                    .supplierId(id)
                    .supplierName(displayName)
                    .acceptedCount(accepted)
                    .totalQuotations(total)
                    .acceptanceRatePercent(rate)
                    .build());
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryCountDTO> getTopCategories() {
        Map<String, Long> merged = new LinkedHashMap<>();
        for (Object[] row : rfqRepository.countRfqsByCategoryRaw()) {
            merged.merge((String) row[0], ((Number) row[1]).longValue(), Long::sum);
        }
        for (Object[] row : inquiryRepository.countInquiriesByCategoryRaw()) {
            merged.merge((String) row[0], ((Number) row[1]).longValue(), Long::sum);
        }

        List<CategoryCountDTO> result = new ArrayList<>();
        merged.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .limit(10)
                .forEach(e -> result.add(CategoryCountDTO.builder().category(e.getKey()).count(e.getValue()).build()));
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CountryCountDTO> getTopCountries() {
        Map<String, Long> merged = new LinkedHashMap<>();
        for (Object[] row : rfqRepository.countRfqsByCountryRaw()) {
            merged.merge((String) row[0], ((Number) row[1]).longValue(), Long::sum);
        }
        for (Object[] row : inquiryRepository.countInquiriesByCountryRaw()) {
            merged.merge((String) row[0], ((Number) row[1]).longValue(), Long::sum);
        }

        List<CountryCountDTO> result = new ArrayList<>();
        merged.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .limit(10)
                .forEach(e -> result.add(CountryCountDTO.builder().country(e.getKey()).count(e.getValue()).build()));
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public List<NegotiationTrendDTO> getNegotiationTrends() {
        List<NegotiationTrendDTO> result = new ArrayList<>();
        for (Object[] row : quotationRepository.countNegotiationsByMonthRaw()) {
            result.add(NegotiationTrendDTO.builder()
                    .month((String) row[0])
                    .negotiationCount(((Number) row[1]).longValue())
                    .build());
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public List<FinancialVolumeDTO> getFinancialVolume() {
        List<FinancialVolumeDTO> result = new ArrayList<>();
        for (Object[] row : quotationRepository.sumFinancialVolumeByCurrencyRaw()) {
            result.add(FinancialVolumeDTO.builder()
                    .currency((String) row[0])
                    .totalVolume((BigDecimal) row[1])
                    .build());
        }
        return result;
    }
}







