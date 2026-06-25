package freight.atexproject.service;

import freight.atexproject.dtos.*;
import freight.atexproject.entity.Inquiry;
import freight.atexproject.entity.Product;

import freight.atexproject.entity.User;
import freight.atexproject.enums.*;
import freight.atexproject.exceptions.BusinessException;
import freight.atexproject.exceptions.ResourceNotFoundException;
import freight.atexproject.mapper.InquiryMapper;
import freight.atexproject.repository.InquiryRepository;
import freight.atexproject.repository.ProductRepository;
import freight.atexproject.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
@Slf4j
public class InquiryServiceImpl implements InquiryService {

    private static final DateTimeFormatter REF_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final InquiryRepository  inquiryRepository;
    private final ProductRepository  productRepository;
    private final UserRepository     userRepository;
    private final InquiryMapper      inquiryMapper;

    public InquiryServiceImpl(
            InquiryRepository inquiryRepository,
            ProductRepository productRepository,
            UserRepository userRepository,
            InquiryMapper inquiryMapper
    ) {
        this.inquiryRepository = inquiryRepository;
        this.productRepository = productRepository;
        this.userRepository    = userRepository;
        this.inquiryMapper     = inquiryMapper;
    }

    // -------------------------------------------------------------------------
    // Create
    // -------------------------------------------------------------------------

    @Override
    @Transactional
    public InquiryResponse create(CreateInquiryRequest request, String buyerEmail) {
        User buyer = loadUser(buyerEmail);

        if (buyer.getRole() != Role.BUYER) {
            throw new BusinessException("Only buyers can create inquiries");
        }

        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", request.productId()));

        if (product.getStatus() != ProductStatus.APPROVED) {
            throw new BusinessException("Inquiries can only be created for APPROVED products");
        }

        Inquiry inquiry = Inquiry.builder()
                .referenceNumber(generateReferenceNumber())
                .buyer(buyer)
                .product(product)
                .title(request.title())
                .description(request.description())
                .form(inquiryMapper.toFormEntity(request.form()))
                .status(InquiryStatus.DRAFT)
                .build();

        Inquiry saved = inquiryRepository.save(inquiry);
        log.info("Inquiry created: {} by buyer: {}", saved.getReferenceNumber(), buyerEmail);

        return inquiryMapper.toResponse(saved);
    }

    // -------------------------------------------------------------------------
    // Read
    // -------------------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public InquiryResponse findById(UUID id) {
        return inquiryRepository.findById(id)
                .map(inquiryMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Inquiry", "id", id));
    }

    @Override
    @Transactional(readOnly = true)
    public InquiryResponse findByReferenceNumber(String referenceNumber) {
        return inquiryRepository.findByReferenceNumber(referenceNumber)
                .map(inquiryMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Inquiry", "referenceNumber", referenceNumber));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InquirySummaryResponse> findMyInquiries(
            String buyerEmail, InquiryStatus status, String search, Pageable pageable
    ) {
        User buyer = loadUser(buyerEmail);
        return inquiryRepository.findByBuyerWithFilters(buyer.getId(), status, search, pageable)
                .map(inquiryMapper::toSummaryResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InquirySummaryResponse> findAllForAdmin(
            InquiryStatus status, UUID buyerId, UUID productId, String search, Pageable pageable
    ) {
        return inquiryRepository.findAllWithFilters(status, buyerId, productId, search, pageable)
                .map(inquiryMapper::toSummaryResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InquirySummaryResponse> findForwardedToMe(String supplierEmail, Pageable pageable) {
        User supplier = loadUser(supplierEmail);
        return inquiryRepository.findForwardedToSupplier(supplier.getId(), pageable)
                .map(inquiryMapper::toSummaryResponse);
    }

    // -------------------------------------------------------------------------
    // Buyer state transitions
    // -------------------------------------------------------------------------

    @Override
    @Transactional
    public InquiryResponse update(UUID id, UpdateInquiryRequest request, String userEmail) {
        Inquiry inquiry = loadInquiryForModification(id, userEmail);

        if (inquiry.getStatus() != InquiryStatus.DRAFT
                && inquiry.getStatus() != InquiryStatus.REJECTED) {
            throw new BusinessException(
                    "Only DRAFT or REJECTED inquiries can be updated. Current status: " + inquiry.getStatus()
            );
        }

        if (request.title() != null)       inquiry.setTitle(request.title());
        if (request.description() != null) inquiry.setDescription(request.description());
        if (request.form() != null)        inquiry.setForm(inquiryMapper.toFormEntity(request.form()));

        if (inquiry.getStatus() == InquiryStatus.REJECTED) {
            inquiry.setStatus(InquiryStatus.DRAFT);
            inquiry.setRejectionReason(null);
        }

        Inquiry saved = inquiryRepository.save(inquiry);
        return inquiryMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public InquiryResponse submit(UUID id, String buyerEmail) {
        Inquiry inquiry = loadInquiryForModification(id, buyerEmail);

        if (inquiry.getStatus() != InquiryStatus.DRAFT) {
            throw new BusinessException(
                    "Only DRAFT inquiries can be submitted. Current status: " + inquiry.getStatus()
            );
        }

        inquiry.setStatus(InquiryStatus.SUBMITTED);

        Inquiry saved = inquiryRepository.save(inquiry);
        log.info("Inquiry submitted: {}", saved.getReferenceNumber());

        return inquiryMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public InquiryResponse cancel(UUID id, String userEmail) {
        Inquiry inquiry = loadInquiryForModification(id, userEmail);

        if (inquiry.getStatus() == InquiryStatus.AWARDED
                || inquiry.getStatus() == InquiryStatus.CLOSED
                || inquiry.getStatus() == InquiryStatus.CANCELLED) {
            throw new BusinessException("Cannot cancel an inquiry with status: " + inquiry.getStatus());
        }

        inquiry.setStatus(InquiryStatus.CANCELLED);
        inquiry.setClosedAt(LocalDateTime.now());

        return inquiryMapper.toResponse(inquiryRepository.save(inquiry));
    }

    // -------------------------------------------------------------------------
    // Admin state transitions
    // -------------------------------------------------------------------------

    @Override
    @Transactional
    public InquiryResponse validate(UUID id, ValidateInquiryRequest request, String adminEmail) {
        Inquiry inquiry = loadInquiry(id);

        if (inquiry.getStatus() != InquiryStatus.SUBMITTED
                && inquiry.getStatus() != InquiryStatus.UNDER_ADMIN_REVIEW) {
            throw new BusinessException(
                    "Only SUBMITTED or UNDER_ADMIN_REVIEW inquiries can be validated. Current status: "
                            + inquiry.getStatus()
            );
        }

        InquiryStatus decision = request.decision();

        if (decision != InquiryStatus.APPROVED && decision != InquiryStatus.REJECTED) {
            throw new BusinessException("Decision must be APPROVED or REJECTED");
        }

        if (decision == InquiryStatus.REJECTED
                && (request.rejectionReason() == null || request.rejectionReason().isBlank())) {
            throw new BusinessException("Rejection reason is required when rejecting an inquiry");
        }

        User admin = loadUser(adminEmail);

        inquiry.setStatus(decision);
        inquiry.setValidatedBy(admin);
        inquiry.setValidatedAt(LocalDateTime.now());
        inquiry.setRejectionReason(request.rejectionReason());
        inquiry.setAdminNotes(request.adminNotes());

        Inquiry saved = inquiryRepository.save(inquiry);
        log.info("Inquiry {} {} by admin {}", inquiry.getReferenceNumber(), decision, adminEmail);

        return inquiryMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public InquiryResponse forwardToSuppliers(UUID id, String adminEmail) {
        Inquiry inquiry = loadInquiry(id);

        if (inquiry.getStatus() != InquiryStatus.APPROVED) {
            throw new BusinessException(
                    "Only APPROVED inquiries can be forwarded to suppliers. Current status: "
                            + inquiry.getStatus()
            );
        }

        inquiry.setStatus(InquiryStatus.FORWARDED_TO_SUPPLIERS);
        inquiry.setForwardedAt(LocalDateTime.now());

        Inquiry saved = inquiryRepository.save(inquiry);
        log.info("Inquiry {} forwarded to suppliers by admin {}", inquiry.getReferenceNumber(), adminEmail);

        return inquiryMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public InquiryResponse award(UUID id, String userEmail) {
        Inquiry inquiry = loadInquiryForModification(id, userEmail);

        if (inquiry.getStatus() != InquiryStatus.FORWARDED_TO_SUPPLIERS) {
            throw new BusinessException(
                    "Only FORWARDED_TO_SUPPLIERS inquiries can be awarded. Current status: "
                            + inquiry.getStatus()
            );
        }

        inquiry.setStatus(InquiryStatus.AWARDED);
        inquiry.setAwardedAt(LocalDateTime.now());

        Inquiry saved = inquiryRepository.save(inquiry);
        log.info("Inquiry {} awarded by {}", inquiry.getReferenceNumber(), userEmail);

        return inquiryMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void delete(UUID id, String userEmail) {
        Inquiry inquiry = loadInquiryForModification(id, userEmail);

        if (inquiry.getStatus() != InquiryStatus.DRAFT
                && inquiry.getStatus() != InquiryStatus.REJECTED
                && inquiry.getStatus() != InquiryStatus.CANCELLED) {
            throw new BusinessException(
                    "Only DRAFT, REJECTED or CANCELLED inquiries can be deleted. Current status: "
                            + inquiry.getStatus()
            );
        }

        inquiryRepository.delete(inquiry);
        log.info("Inquiry {} deleted by {}", inquiry.getReferenceNumber(), userEmail);
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private Inquiry loadInquiry(UUID id) {
        return inquiryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Inquiry", "id", id));
    }

    private Inquiry loadInquiryForModification(UUID id, String userEmail) {
        Inquiry inquiry = loadInquiry(id);
        User user = loadUser(userEmail);

        if (user.getRole() == Role.ADMIN) {
            return inquiry;
        }

        if (!inquiry.getBuyer().getEmail().equals(userEmail)) {
            throw new BusinessException("Access denied: inquiry does not belong to the current buyer");
        }

        return inquiry;
    }

    private User loadUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
    }

    private String generateReferenceNumber() {
        String datePart   = LocalDateTime.now().format(REF_DATE_FORMAT);
        String uniquePart = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String candidate  = "INQ-" + datePart + "-" + uniquePart;

        while (inquiryRepository.existsByReferenceNumber(candidate)) {
            uniquePart = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            candidate  = "INQ-" + datePart + "-" + uniquePart;
        }

        return candidate;
    }
}