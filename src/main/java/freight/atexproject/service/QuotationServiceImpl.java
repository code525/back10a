package freight.atexproject.service;

import freight.atexproject.dtos.*;
import freight.atexproject.entity.*;
import freight.atexproject.enums.*;
import freight.atexproject.service.NotificationService;
import freight.atexproject.exceptions.*;
import freight.atexproject.mapper.QuotationMapper;
import freight.atexproject.repository.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
public class QuotationServiceImpl implements QuotationService {

    private static final DateTimeFormatter REF_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final QuotationRepository quotationRepository;
    private final InquiryRepository   inquiryRepository;
    private final RfqRepository       rfqRepository;
    private final UserRepository      userRepository;
    private final QuotationMapper     quotationMapper;
    private final NotificationService notificationService;

    public QuotationServiceImpl(
            QuotationRepository quotationRepository,
            InquiryRepository inquiryRepository,
            RfqRepository rfqRepository,
            UserRepository userRepository,
            QuotationMapper quotationMapper,
            NotificationService notificationService
    ) {
        this.quotationRepository = quotationRepository;
        this.inquiryRepository   = inquiryRepository;
        this.rfqRepository       = rfqRepository;
        this.userRepository      = userRepository;
        this.quotationMapper     = quotationMapper;
        this.notificationService = notificationService;
    }

    // -------------------------------------------------------------------------
    // Create
    // -------------------------------------------------------------------------

    @Override
    @Transactional
    public QuotationResponse create(CreateQuotationRequest request, String supplierEmail) {
        User supplier = loadUser(supplierEmail);

        if (supplier.getRole() != Role.SUPPLIER) {
            throw new BusinessException("Only suppliers can submit quotations");
        }

        boolean hasInquiry = request.inquiryId() != null;
        boolean hasRfq     = request.rfqId() != null;

        if (hasInquiry == hasRfq) {
            throw new BusinessException("A quotation must reference exactly one of inquiryId or rfqId");
        }

        Quotation quotation = Quotation.builder()
                .referenceNumber(generateReferenceNumber())
                .supplier(supplier)
                .price(request.price())
                .currency(request.currency() != null ? request.currency() : "USD")
                .availableQuantity(request.availableQuantity())
                .deliveryTimeDays(request.deliveryTimeDays())
                .validityDays(request.validityDays())
                .paymentConditions(request.paymentConditions())
                .notes(request.notes())
                .status(QuotationStatus.DRAFT)
                .build();

        if (hasInquiry) {
            Inquiry inquiry = inquiryRepository.findById(request.inquiryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Inquiry", "id", request.inquiryId()));

            if (inquiry.getStatus() != InquiryStatus.FORWARDED_TO_SUPPLIERS) {
                throw new BusinessException("Quotations can only be submitted for inquiries FORWARDED_TO_SUPPLIERS");
            }

            if (!inquiry.getProduct().getSupplier().getId().equals(supplier.getId())) {
                throw new BusinessException("Only the product's owning supplier can quote this inquiry");
            }

            if (quotationRepository.existsByInquiryIdAndSupplierId(inquiry.getId(), supplier.getId())) {
                throw new DuplicateResourceException("A quotation already exists for this inquiry from your account");
            }

            quotation.setInquiry(inquiry);
        } else {
            Rfq rfq = rfqRepository.findById(request.rfqId())
                    .orElseThrow(() -> new ResourceNotFoundException("RFQ", "id", request.rfqId()));

            if (rfq.getStatus() != RfqStatus.PUBLISHED) {
                throw new BusinessException("Quotations can only be submitted for PUBLISHED RFQs");
            }

            if (quotationRepository.existsByRfqIdAndSupplierId(rfq.getId(), supplier.getId())) {
                throw new DuplicateResourceException("A quotation already exists for this RFQ from your account");
            }

            quotation.setRfq(rfq);
        }

        Quotation saved = quotationRepository.save(quotation);
        log.info("Quotation created: {} by supplier: {}", saved.getReferenceNumber(), supplierEmail);

        return quotationMapper.toResponse(saved);
    }

    // -------------------------------------------------------------------------
    // Read
    // -------------------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public QuotationResponse findById(UUID id, String requesterEmail) {
        Quotation quotation = loadQuotation(id);
        User requester = loadUser(requesterEmail);
        assertCanView(quotation, requester);
        return quotationMapper.toResponse(quotation);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<QuotationSummaryResponse> findByInquiry(
            UUID inquiryId, String requesterEmail, QuotationStatus status, Pageable pageable
    ) {
        Inquiry inquiry = inquiryRepository.findById(inquiryId)
                .orElseThrow(() -> new ResourceNotFoundException("Inquiry", "id", inquiryId));

        User requester = loadUser(requesterEmail);
        boolean isAdmin = requester.getRole() == Role.ADMIN;
        boolean isOwner = inquiry.getBuyer().getId().equals(requester.getId());

        if (!isOwner && !isAdmin) {
            throw new BusinessException("Access denied: inquiry does not belong to the current user");
        }

        // Buyers only see SUBMITTED+ quotations, never DRAFTs
        QuotationStatus effectiveStatus = resolveStatusForBuyer(requester, status);

        return quotationRepository.findByInquiryWithFilters(inquiryId, effectiveStatus, pageable)
                .map(quotationMapper::toSummaryResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<QuotationSummaryResponse> findByRfq(
            UUID rfqId, String requesterEmail, QuotationStatus status, Pageable pageable
    ) {
        Rfq rfq = rfqRepository.findById(rfqId)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ", "id", rfqId));

        User requester = loadUser(requesterEmail);
        boolean isAdmin = requester.getRole() == Role.ADMIN;
        boolean isOwner = rfq.getBuyer().getId().equals(requester.getId());

        if (!isOwner && !isAdmin) {
            throw new BusinessException("Access denied: RFQ does not belong to the current user");
        }

        // Buyers only see SUBMITTED+ quotations, never DRAFTs
        QuotationStatus effectiveStatus = resolveStatusForBuyer(requester, status);

        return quotationRepository.findByRfqWithFilters(rfqId, effectiveStatus, pageable)
                .map(quotationMapper::toSummaryResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<QuotationSummaryResponse> findMyQuotations(
            String supplierEmail, QuotationStatus status, Pageable pageable
    ) {
        User supplier = loadUser(supplierEmail);
        return quotationRepository.findBySupplierWithFilters(supplier.getId(), status, pageable)
                .map(quotationMapper::toSummaryResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<QuotationSummaryResponse> findAllForAdmin(
            UUID inquiryId, UUID rfqId, UUID supplierId, QuotationStatus status, Pageable pageable
    ) {
        return quotationRepository.findAllWithFilters(status, inquiryId, rfqId, supplierId, pageable)
                .map(quotationMapper::toSummaryResponse);
    }

    // -------------------------------------------------------------------------
    // Update
    // -------------------------------------------------------------------------

    @Override
    @Transactional
    public QuotationResponse update(UUID id, UpdateQuotationRequest request, String supplierEmail) {
        Quotation quotation = loadQuotationOwnedBySupplier(id, supplierEmail);

        if (quotation.getStatus() != QuotationStatus.DRAFT) {
            throw new BusinessException("Only DRAFT quotations can be updated. Current status: " + quotation.getStatus());
        }

        if (request.price() != null)              quotation.setPrice(request.price());
        if (request.currency() != null)            quotation.setCurrency(request.currency());
        if (request.availableQuantity() != null)   quotation.setAvailableQuantity(request.availableQuantity());
        if (request.deliveryTimeDays() != null)    quotation.setDeliveryTimeDays(request.deliveryTimeDays());
        if (request.validityDays() != null)        quotation.setValidityDays(request.validityDays());
        if (request.paymentConditions() != null)   quotation.setPaymentConditions(request.paymentConditions());
        if (request.notes() != null)               quotation.setNotes(request.notes());

        Quotation updated = quotationRepository.save(quotation);
        log.info("Quotation updated: {}", updated.getReferenceNumber());

        return quotationMapper.toResponse(updated);
    }

    // -------------------------------------------------------------------------
    // State transitions
    // -------------------------------------------------------------------------

    @Override
    @Transactional
    public QuotationResponse submit(UUID id, String supplierEmail) {
        Quotation quotation = loadQuotationOwnedBySupplier(id, supplierEmail);

        if (quotation.getStatus() != QuotationStatus.DRAFT) {
            throw new BusinessException("Only DRAFT quotations can be submitted. Current status: " + quotation.getStatus());
        }

        quotation.setStatus(QuotationStatus.SUBMITTED);
        quotation.setSubmittedAt(LocalDateTime.now());

        Quotation submitted = quotationRepository.save(quotation);
        User buyer = getBuyer(submitted);
        if (buyer != null) {
            notificationService.send(
                    buyer,
                    NotificationType.QUOTATION_RECEIVED,
                    "Nouvelle offre reçue de " + submitted.getSupplier().getEmail()
                            + " pour " + getParentReference(submitted),
                    submitted.getId(),
                    "QUOTATION"
            );
        }
        log.info("Quotation submitted: {}", submitted.getReferenceNumber());

        return quotationMapper.toResponse(submitted);
    }

    @Override
    @Transactional
    public QuotationResponse withdraw(UUID id, String supplierEmail) {
        Quotation quotation = loadQuotationOwnedBySupplier(id, supplierEmail);

        if (quotation.getStatus() != QuotationStatus.SUBMITTED) {
            throw new BusinessException(
                    "Only SUBMITTED quotations can be withdrawn. Current status: " + quotation.getStatus()
            );
        }

        quotation.setStatus(QuotationStatus.WITHDRAWN);

        Quotation withdrawn = quotationRepository.save(quotation);

        User buyer = getBuyer(withdrawn);
        if (buyer != null) {
            notificationService.send(
                    buyer,
                    NotificationType.QUOTATION_WITHDRAWN,
                    "L'offre " + withdrawn.getReferenceNumber() + " a été retirée par le fournisseur.",
                    withdrawn.getId(),
                    "QUOTATION"
            );
        }
        log.info("Quotation withdrawn: {}", withdrawn.getReferenceNumber());

        return quotationMapper.toResponse(withdrawn);
    }


    @Override
    @Transactional
    public QuotationResponse review(UUID id, ReviewQuotationRequest request, String buyerEmail) {
        Quotation quotation = loadQuotation(id);
        User buyer = loadUser(buyerEmail);

        if (!isParentOwnedByBuyer(quotation, buyer)) {
            throw new BusinessException("Only the buyer who owns the inquiry/RFQ can review quotations");
        }

        if (quotation.getStatus() != QuotationStatus.SUBMITTED) {
            throw new BusinessException(
                    "Only SUBMITTED quotations can be reviewed. Current status: " + quotation.getStatus()
            );
        }

        QuotationStatus decision = request.decision();

        if (decision != QuotationStatus.ACCEPTED && decision != QuotationStatus.REJECTED) {
            throw new BusinessException("Decision must be ACCEPTED or REJECTED");
        }

        if (decision == QuotationStatus.REJECTED
                && (request.rejectionReason() == null || request.rejectionReason().isBlank())) {
            throw new BusinessException("Rejection reason is required when rejecting a quotation");
        }

        quotation.setStatus(decision);
        quotation.setReviewedBy(buyer);
        quotation.setReviewedAt(LocalDateTime.now());

        if (decision == QuotationStatus.REJECTED) {
            quotation.setRejectionReason(request.rejectionReason());
        }

        Quotation reviewed = quotationRepository.save(quotation);
        log.info("Quotation {} {} by {}", reviewed.getReferenceNumber(), decision, buyerEmail);

        if (decision == QuotationStatus.ACCEPTED) {
            notificationService.send(
                    reviewed.getSupplier(),
                    NotificationType.QUOTATION_ACCEPTED,
                    "Félicitations ! Votre offre " + reviewed.getReferenceNumber() + " a été acceptée.",
                    reviewed.getId(),
                    "QUOTATION"
            );
            awardParent(reviewed);
        } else {
            notificationService.send(
                    reviewed.getSupplier(),
                    NotificationType.QUOTATION_REJECTED,
                    "Votre offre " + reviewed.getReferenceNumber() + " a été rejetée. Raison : " + request.rejectionReason(),
                    reviewed.getId(),
                    "QUOTATION"
            );
        }

        return quotationMapper.toResponse(reviewed);
    }

    @Override
    @Transactional
    public void delete(UUID id, String supplierEmail) {
        Quotation quotation = loadQuotationOwnedBySupplier(id, supplierEmail);

        if (quotation.getStatus() != QuotationStatus.DRAFT) {
            throw new BusinessException(
                    "Only DRAFT quotations can be deleted. Current status: " + quotation.getStatus()
            );
        }

        quotationRepository.delete(quotation);
        log.info("Quotation deleted: {} by supplier: {}", quotation.getReferenceNumber(), supplierEmail);
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private void awardParent(Quotation accepted) {
        if (accepted.getInquiry() != null) {
            Inquiry inquiry = accepted.getInquiry();
            inquiry.setStatus(InquiryStatus.AWARDED);
            inquiry.setAwardedAt(LocalDateTime.now());
            inquiryRepository.save(inquiry);

            rejectSiblingQuotations(quotationRepository.findByInquiryWithFilters(
                    inquiry.getId(), QuotationStatus.SUBMITTED, Pageable.unpaged()
            ), accepted.getId());

        } else if (accepted.getRfq() != null) {
            Rfq rfq = accepted.getRfq();
            rfq.setStatus(RfqStatus.AWARDED);
            rfq.setAwardedAt(LocalDateTime.now());
            rfqRepository.save(rfq);

            rejectSiblingQuotations(quotationRepository.findByRfqWithFilters(
                    rfq.getId(), QuotationStatus.SUBMITTED, Pageable.unpaged()
            ), accepted.getId());
        }
    }

    private void rejectSiblingQuotations(Page<Quotation> siblings, UUID acceptedId) {
        List<Quotation> toReject = siblings.getContent().stream()
                .filter(q -> !q.getId().equals(acceptedId))
                .peek(q -> {
                    q.setStatus(QuotationStatus.REJECTED);
                    q.setRejectionReason("Another supplier was awarded for this request");
                    q.setReviewedAt(LocalDateTime.now());
                })
                .toList();
        quotationRepository.saveAll(toReject);
    }

    private boolean isParentOwnedByBuyer(Quotation quotation, User buyer) {
        if (quotation.getInquiry() != null) {
            return quotation.getInquiry().getBuyer().getId().equals(buyer.getId());
        }
        if (quotation.getRfq() != null) {
            return quotation.getRfq().getBuyer().getId().equals(buyer.getId());
        }
        return false;
    }

    private Quotation loadQuotation(UUID id) {
        return quotationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Quotation", "id", id));
    }

    private Quotation loadQuotationOwnedBySupplier(UUID id, String supplierEmail) {
        Quotation quotation = loadQuotation(id);
        if (!quotation.getSupplier().getEmail().equals(supplierEmail)) {
            throw new BusinessException("Access denied: quotation does not belong to the current supplier");
        }
        return quotation;
    }

    private User loadUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
    }

    private void assertCanView(Quotation quotation, User requester) {

        boolean isAdmin = requester.getRole() == Role.ADMIN;
        boolean isOwner = quotation.getSupplier().getId().equals(requester.getId());

        if (isAdmin || isOwner) {
            return;
        }

        if (requester.getRole() == Role.BUYER
                && isParentOwnedByBuyer(quotation, requester)) {

            if (quotation.getStatus() == QuotationStatus.DRAFT) {
                throw new BusinessException(
                        "Draft quotations are not visible to buyers"
                );
            }

            return;
        }

        throw new BusinessException(
                "Access denied: you are not authorized to view this quotation"
        );
    }

    private String generateReferenceNumber() {
        String datePart   = LocalDateTime.now().format(REF_DATE_FORMAT);
        String uniquePart = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String candidate  = "QT-" + datePart + "-" + uniquePart;

        while (quotationRepository.existsByReferenceNumber(candidate)) {
            uniquePart = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            candidate  = "QT-" + datePart + "-" + uniquePart;
        }

        return candidate;
    }
    /**
     * Buyers must never see DRAFT quotations.
     * - If the buyer requests no filter (null) → exclude DRAFTs by defaulting to SUBMITTED.
     * - If the buyer explicitly requests DRAFT → reject with a clear error.
     * - Admins and suppliers are unaffected.
     */
    private QuotationStatus resolveStatusForBuyer(User requester, QuotationStatus requestedStatus) {
        if (requester.getRole() != Role.BUYER) {
            return requestedStatus; // admin/supplier: aucune restriction
        }
        if (requestedStatus == QuotationStatus.DRAFT) {
            throw new BusinessException("Buyers cannot filter quotations by DRAFT status");
        }
        // Buyer sans filtre → on force SUBMITTED pour exclure les DRAFTs
        // Buyer avec un filtre valide (SUBMITTED, APPROVED, REJECTED, WITHDRAWN) → on laisse passer
        return requestedStatus != null ? requestedStatus : QuotationStatus.SUBMITTED;
    }

    private User getBuyer(Quotation quotation) {
        if (quotation.getInquiry() != null) return quotation.getInquiry().getBuyer();
        if (quotation.getRfq() != null)     return quotation.getRfq().getBuyer();
        return null;
    }

    private String getParentReference(Quotation quotation) {
        if (quotation.getInquiry() != null) return "l'inquiry " + quotation.getInquiry().getReferenceNumber();
        if (quotation.getRfq() != null)     return "le RFQ " + quotation.getRfq().getReferenceNumber();
        return "une demande";
    }


}