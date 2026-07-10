package freight.atexproject.service;

import freight.atexproject.dtos.AdminDashboardStatsResponse;
import freight.atexproject.dtos.BuyerDashboardStatsResponse;
import freight.atexproject.dtos.SupplierDashboardStatsResponse;
import freight.atexproject.entity.User;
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
}