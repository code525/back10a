package freight.atexproject.service;

import freight.atexproject.dtos.*;
import freight.atexproject.entity.*;
import freight.atexproject.enums.*;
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
    private final QuotationNegotiationRepository negotiationRepository;

    public QuotationServiceImpl(
            QuotationRepository quotationRepository,
            InquiryRepository inquiryRepository,
            RfqRepository rfqRepository,
            UserRepository userRepository,
            QuotationMapper quotationMapper,
            NotificationService notificationService,
            QuotationNegotiationRepository negotiationRepository
    ) {
        this.quotationRepository = quotationRepository;
        this.inquiryRepository   = inquiryRepository;
        this.rfqRepository       = rfqRepository;
        this.userRepository      = userRepository;
        this.quotationMapper     = quotationMapper;
        this.notificationService = notificationService;
        this.negotiationRepository = negotiationRepository;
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

//    @Override
//    @Transactional(readOnly = true)
//    public Page<QuotationSummaryResponse> findByInquiry(
//            UUID inquiryId, String requesterEmail, QuotationStatus status, Pageable pageable
//    ) {
//        Inquiry inquiry = inquiryRepository.findById(inquiryId)
//                .orElseThrow(() -> new ResourceNotFoundException("Inquiry", "id", inquiryId));
//
//        User requester = loadUser(requesterEmail);
//        boolean isAdmin = requester.getRole() == Role.ADMIN;
//        boolean isOwner = inquiry.getBuyer().getId().equals(requester.getId());
//
//        if (!isOwner && !isAdmin) {
//            throw new BusinessException("Access denied: inquiry does not belong to the current user");
//        }
//
//        // Buyers only see SUBMITTED+ quotations, never DRAFTs
//        QuotationStatus effectiveStatus = resolveStatusForBuyer(requester, status);
//
//        return quotationRepository.findByInquiryWithFilters(inquiryId, effectiveStatus, pageable)
//                .map(quotationMapper::toSummaryResponse);
//    }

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

        QuotationStatus effectiveStatus = resolveStatusForBuyer(requester, status);

        Page<Quotation> page = quotationRepository.findByInquiryWithFilters(inquiryId, effectiveStatus, pageable);

        // Sécurité : si aucun filtre explicite et que le requester est un
        // buyer, on exclut manuellement les DRAFT (jamais censés lui être
        // visibles), sans pour autant cacher NEGOTIATING/ACCEPTED/etc.
        if (requester.getRole() == Role.BUYER && effectiveStatus == null) {
            List<Quotation> filtered = page.getContent().stream()
                    .filter(q -> q.getStatus() != QuotationStatus.DRAFT)
                    .toList();
            page = new org.springframework.data.domain.PageImpl<>(filtered, pageable, filtered.size());
        }

        return page.map(quotationMapper::toSummaryResponse);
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

    @Override
    @Transactional
    public QuotationResponse counterOffer(UUID quotationId, CounterOfferRequest request, String requesterEmail) {
        Quotation quotation = loadQuotation(quotationId);
        User requester = loadUser(requesterEmail);

        NegotiationRole requesterRole = resolveNegotiationRole(quotation, requester);

        if (quotation.getStatus() != QuotationStatus.SUBMITTED
                && quotation.getStatus() != QuotationStatus.NEGOTIATING) {
            throw new BusinessException(
                    "Counter-offers are only allowed on SUBMITTED or NEGOTIATING quotations. Current status: "
                            + quotation.getStatus()
            );
        }

        // Empêche de contre-proposer sur sa propre dernière proposition
        negotiationRepository.findFirstByQuotationIdOrderByCreatedAtDesc(quotationId).ifPresent(last -> {
            if (last.getProposedByRole() == requesterRole) {
                throw new BusinessException("Waiting for the other party to respond to your last offer");
            }
        });

        QuotationNegotiation negotiation = QuotationNegotiation.builder()
                .quotation(quotation)
                .proposedBy(requester)
                .proposedByRole(requesterRole)
                .price(request.price())
                .currency(request.currency() != null ? request.currency() : quotation.getCurrency())
                .availableQuantity(request.availableQuantity())
                .deliveryTimeDays(request.deliveryTimeDays())
                .validityDays(request.validityDays())
                .paymentConditions(request.paymentConditions())
                .message(request.message())
                .build();

        negotiationRepository.save(negotiation);

        quotation.setStatus(QuotationStatus.NEGOTIATING);
        Quotation saved = quotationRepository.save(quotation);

        notifyOtherParty(
                saved, requesterRole,
                NotificationType.QUOTATION_COUNTERED,
                "Contre-offre reçue sur " + saved.getReferenceNumber() + " : "
                        + request.price() + " " + (request.currency() != null ? request.currency() : saved.getCurrency())
        );

        log.info("Counter-offer submitted on {} by {} ({})", saved.getReferenceNumber(), requesterEmail, requesterRole);

        return quotationMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public QuotationResponse acceptNegotiation(UUID quotationId, String requesterEmail) {
        Quotation quotation = loadQuotation(quotationId);
        User requester = loadUser(requesterEmail);
        NegotiationRole requesterRole = resolveNegotiationRole(quotation, requester);

        if (quotation.getStatus() != QuotationStatus.NEGOTIATING) {
            throw new BusinessException(
                    "Only NEGOTIATING quotations can be accepted this way. Current status: " + quotation.getStatus()
            );
        }

        QuotationNegotiation last = negotiationRepository.findFirstByQuotationIdOrderByCreatedAtDesc(quotationId)
                .orElseThrow(() -> new BusinessException("No negotiation history found"));

        if (last.getProposedByRole() == requesterRole) {
            throw new BusinessException("You cannot accept your own proposal");
        }

        // Applique les conditions de la dernière proposition à l'offre officielle
        quotation.setPrice(last.getPrice());
        quotation.setCurrency(last.getCurrency());
        if (last.getAvailableQuantity() != null) quotation.setAvailableQuantity(last.getAvailableQuantity());
        if (last.getDeliveryTimeDays() != null)  quotation.setDeliveryTimeDays(last.getDeliveryTimeDays());
        if (last.getValidityDays() != null)      quotation.setValidityDays(last.getValidityDays());
        if (last.getPaymentConditions() != null) quotation.setPaymentConditions(last.getPaymentConditions());

        quotation.setStatus(QuotationStatus.ACCEPTED);
        quotation.setReviewedAt(LocalDateTime.now());
        if (requesterRole == NegotiationRole.BUYER) {
            quotation.setReviewedBy(requester);
        }

        Quotation saved = quotationRepository.save(quotation);

        notifyOtherParty(
                saved, requesterRole,
                NotificationType.QUOTATION_ACCEPTED,
                "Votre proposition sur " + saved.getReferenceNumber() + " a été acceptée !"
        );

        // Le deal n'est définitivement scellé (attribution du parent) que
        // lorsque c'est le BUYER qui accepte — cohérent avec la règle
        // métier existante ("admin does not review quotations").
        if (requesterRole == NegotiationRole.BUYER) {
            awardParent(saved);
        }

        log.info("Negotiation accepted on {} by {} ({})", saved.getReferenceNumber(), requesterEmail, requesterRole);

        return quotationMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public QuotationResponse rejectNegotiation(UUID quotationId, RejectNegotiationRequest request, String requesterEmail) {
        Quotation quotation = loadQuotation(quotationId);
        User requester = loadUser(requesterEmail);
        NegotiationRole requesterRole = resolveNegotiationRole(quotation, requester);

        if (quotation.getStatus() != QuotationStatus.NEGOTIATING
                && quotation.getStatus() != QuotationStatus.SUBMITTED) {
            throw new BusinessException(
                    "Only SUBMITTED or NEGOTIATING quotations can be rejected this way. Current status: "
                            + quotation.getStatus()
            );
        }

        quotation.setStatus(QuotationStatus.REJECTED);
        quotation.setRejectionReason(request.reason());
        quotation.setReviewedAt(LocalDateTime.now());
        if (requesterRole == NegotiationRole.BUYER) {
            quotation.setReviewedBy(requester);
        }

        Quotation saved = quotationRepository.save(quotation);

        notifyOtherParty(
                saved, requesterRole,
                NotificationType.QUOTATION_REJECTED,
                "La négociation sur " + saved.getReferenceNumber() + " a été close (rejetée)."
                        + (request.reason() != null ? " Raison : " + request.reason() : "")
        );

        log.info("Negotiation rejected on {} by {} ({})", saved.getReferenceNumber(), requesterEmail, requesterRole);

        return quotationMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<NegotiationResponse> getNegotiationHistory(UUID quotationId, String requesterEmail) {
        Quotation quotation = loadQuotation(quotationId);
        User requester = loadUser(requesterEmail);
        assertCanView(quotation, requester); // réutilise la méthode déjà existante

        return negotiationRepository.findByQuotationIdOrderByCreatedAtAsc(quotationId).stream()
                .map(n -> NegotiationResponse.builder()
                        .id(n.getId())
                        .proposedByRole(n.getProposedByRole())
                        .proposedByName(n.getProposedBy().getFirstName() + " " + n.getProposedBy().getLastName())
                        .price(n.getPrice())
                        .currency(n.getCurrency())
                        .availableQuantity(n.getAvailableQuantity())
                        .deliveryTimeDays(n.getDeliveryTimeDays())
                        .validityDays(n.getValidityDays())
                        .paymentConditions(n.getPaymentConditions())
                        .message(n.getMessage())
                        .createdAt(n.getCreatedAt())
                        .build())
                .toList();
    }


    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------


    private NegotiationRole resolveNegotiationRole(Quotation quotation, User requester) {
        if (quotation.getSupplier().getId().equals(requester.getId())) {
            return NegotiationRole.SUPPLIER;
        }
        if (isParentOwnedByBuyer(quotation, requester)) {
            return NegotiationRole.BUYER;
        }
        throw new BusinessException("Access denied: you are not a party to this quotation");
    }

    private void notifyOtherParty(Quotation quotation, NegotiationRole actingRole, NotificationType type, String message) {
        if (actingRole == NegotiationRole.BUYER) {
            notificationService.send(quotation.getSupplier(), type, message, quotation.getId(), "QUOTATION");
        } else {
            User buyer = getBuyer(quotation);
            if (buyer != null) {
                notificationService.send(buyer, type, message, quotation.getId(), "QUOTATION");
            }
        }
    }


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
//    private QuotationStatus resolveStatusForBuyer(User requester, QuotationStatus requestedStatus) {
//        if (requester.getRole() != Role.BUYER) {
//            return requestedStatus; // admin/supplier: aucune restriction
//        }
//        if (requestedStatus == QuotationStatus.DRAFT) {
//            throw new BusinessException("Buyers cannot filter quotations by DRAFT status");
//        }
//        // Buyer sans filtre → on force SUBMITTED pour exclure les DRAFTs
//        // Buyer avec un filtre valide (SUBMITTED, APPROVED, REJECTED, WITHDRAWN) → on laisse passer
//        return requestedStatus != null ? requestedStatus : QuotationStatus.SUBMITTED;
//    }

    private QuotationStatus resolveStatusForBuyer(User requester, QuotationStatus requestedStatus) {
        if (requester.getRole() != Role.BUYER) {
            return requestedStatus; // admin/supplier: aucune restriction
        }
        if (requestedStatus == QuotationStatus.DRAFT) {
            throw new BusinessException("Buyers cannot filter quotations by DRAFT status");
        }
        // On laisse passer null tel quel : le repository doit traiter
        // "status IS NULL" comme "pas de filtre" (tous statuts sauf DRAFT,
        // exclus juste en dessous). Avant, on forçait SUBMITTED, ce qui
        // cachait à tort NEGOTIATING/ACCEPTED/REJECTED/WITHDRAWN au buyer.
        return requestedStatus;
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