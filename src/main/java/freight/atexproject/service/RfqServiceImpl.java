package freight.atexproject.service;

import freight.atexproject.dtos.*;
import freight.atexproject.entity.Rfq;
import freight.atexproject.entity.User;
import freight.atexproject.enums.NotificationType;
import freight.atexproject.enums.RfqPriority;
import freight.atexproject.enums.RfqStatus;
import freight.atexproject.enums.Role;
import freight.atexproject.exceptions.BusinessException;
import freight.atexproject.exceptions.ResourceNotFoundException;
import freight.atexproject.mapper.InquiryMapper;
import freight.atexproject.mapper.RfqMapper;
import freight.atexproject.repository.RfqRepository;
import freight.atexproject.repository.RfqSpecification;
import freight.atexproject.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
@Slf4j
public class RfqServiceImpl implements RfqService {

    private static final DateTimeFormatter REF_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final RfqRepository  rfqRepository;
    private final UserRepository userRepository;
    private final RfqMapper      rfqMapper;
    private final InquiryMapper inquiryMapper;
    private final NotificationService notificationService;

    public RfqServiceImpl(
            RfqRepository rfqRepository,
            UserRepository userRepository,
            RfqMapper rfqMapper,
            InquiryMapper inquiryMapper,
            NotificationService notificationService
    ) {
        this.rfqRepository  = rfqRepository;
        this.userRepository = userRepository;
        this.rfqMapper      = rfqMapper;
        this.inquiryMapper  = inquiryMapper;
        this.notificationService = notificationService;
    }

    // -------------------------------------------------------------------------
    // Create
    // -------------------------------------------------------------------------

    @Override
    @Transactional
    public RfqResponse create(CreateRfqRequest request, String buyerEmail) {
        User buyer = loadUser(buyerEmail);

        if (buyer.getRole() != Role.BUYER) {
            throw new BusinessException("Only buyers can create RFQs");
        }

        Rfq rfq = Rfq.builder()
                .referenceNumber(generateReferenceNumber())
                .buyer(buyer)
                .title(request.title())
                .description(request.description())
                .priority(request.priority())
                .productName(request.productName())
                .productCategory(request.productCategory())
                .productSpecifications(request.productSpecifications())
                .form(inquiryMapper.toFormEntity(request.form()))
                .status(RfqStatus.DRAFT)
                .build();

        Rfq saved = rfqRepository.save(rfq);
        log.info("RFQ created: {} by buyer: {}", saved.getReferenceNumber(), buyerEmail);

        return rfqMapper.toResponse(saved);
    }

    // -------------------------------------------------------------------------
    // Read
    // -------------------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public RfqResponse findById(UUID id, String callerEmail, String callerRole) {
        Rfq rfq = loadRfq(id);

        if (callerRole.equals("ROLE_ADMIN")) {
            if (rfq.getStatus() == RfqStatus.DRAFT) {
                throw new BusinessException("Access denied: RFQ is still a draft");
            }
            return rfqMapper.toResponse(rfq);
        }

        if (callerRole.equals("ROLE_BUYER")) {
            if (!rfq.getBuyer().getEmail().equals(callerEmail))
                throw new BusinessException("Access denied: RFQ does not belong to you");
            return rfqMapper.toResponse(rfq);
        }

        if (callerRole.equals("ROLE_SUPPLIER")) {
            if (rfq.getStatus() != RfqStatus.PUBLISHED)
                throw new BusinessException("Access denied: RFQ is not published");

            boolean isPublic = rfq.getTargetedSuppliers().isEmpty();
            boolean isTargeted = rfq.getTargetedSuppliers().stream()
                    .anyMatch(s -> s.getEmail().equals(callerEmail));

            if (!isPublic && !isTargeted)
                throw new BusinessException("Access denied: RFQ not targeted to you");

            return rfqMapper.toResponse(rfq);
        }

        throw new BusinessException("Access denied");
    }

    @Override
    @Transactional(readOnly = true)
    public RfqResponse findByReferenceNumber(String referenceNumber, String callerEmail, String callerRole) {
        Rfq rfq = rfqRepository.findByReferenceNumber(referenceNumber)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ", "referenceNumber", referenceNumber));

        if (callerRole.equals("ROLE_ADMIN")) {
            if (rfq.getStatus() == RfqStatus.DRAFT) {
                throw new BusinessException("Access denied: RFQ is still a draft");
            }
            return rfqMapper.toResponse(rfq);
        }

        if (callerRole.equals("ROLE_BUYER")) {
            if (!rfq.getBuyer().getEmail().equals(callerEmail))
                throw new BusinessException("Access denied: RFQ does not belong to you");
            return rfqMapper.toResponse(rfq);
        }

        if (callerRole.equals("ROLE_SUPPLIER")) {
            if (rfq.getStatus() != RfqStatus.PUBLISHED)
                throw new BusinessException("Access denied: RFQ is not published");

            boolean isPublic = rfq.getTargetedSuppliers().isEmpty();
            boolean isTargeted = rfq.getTargetedSuppliers().stream()
                    .anyMatch(s -> s.getEmail().equals(callerEmail));

            if (!isPublic && !isTargeted)
                throw new BusinessException("Access denied: RFQ not targeted to you");

            return rfqMapper.toResponse(rfq);
        }

        throw new BusinessException("Access denied");
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RfqSummaryResponse> findAllForAdmin(
            RfqStatus status, RfqPriority priority, UUID buyerId, String search, Pageable pageable
    ) {
        // Un admin ne doit jamais voir ni filtrer sur les RFQ en DRAFT
        if (status == RfqStatus.DRAFT) {
            throw new BusinessException("Admins cannot view draft RFQs");
        }

        Specification<Rfq> spec = RfqSpecification.forAdmin(status, priority, buyerId, search, null)
                .and((root, query, cb) -> cb.notEqual(root.get("status"), RfqStatus.DRAFT));

        return rfqRepository.findAll(spec, pageable)
                .map(rfqMapper::toSummaryResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RfqSummaryResponse> findAllForBuyer(
            String buyerEmail, RfqStatus status, RfqPriority priority, String search, Pageable pageable
    ) {
        User buyer = loadUser(buyerEmail);
        return rfqRepository.findAll(
                RfqSpecification.forBuyer(buyer.getId(), status, priority, search),
                pageable
        ).map(rfqMapper::toSummaryResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RfqSummaryResponse> findPublished(String supplierEmail, Pageable pageable) {
        User supplier = loadUser(supplierEmail);
        return rfqRepository.findAll(
                RfqSpecification.forSupplier(supplier.getId()),
                pageable
        ).map(rfqMapper::toSummaryResponse);
    }

    // -------------------------------------------------------------------------
    // Buyer state transitions
    // -------------------------------------------------------------------------

    @Override
    @Transactional
    public RfqResponse update(UUID id, UpdateRfqRequest request, String buyerEmail) {
        Rfq rfq = loadRfqOwnedByBuyer(id, buyerEmail);

        if (rfq.getStatus() != RfqStatus.DRAFT && rfq.getStatus() != RfqStatus.REJECTED) {
            throw new BusinessException(
                    "Only DRAFT or REJECTED RFQs can be updated. Current status: " + rfq.getStatus()
            );
        }

        if (request.title() != null)                  rfq.setTitle(request.title());
        if (request.description() != null)             rfq.setDescription(request.description());
        if (request.priority() != null)                 rfq.setPriority(request.priority());
        if (request.productName() != null)              rfq.setProductName(request.productName());
        if (request.productCategory() != null)          rfq.setProductCategory(request.productCategory());
        if (request.productSpecifications() != null)    rfq.setProductSpecifications(request.productSpecifications());
        if (request.form() != null)                      rfq.setForm(inquiryMapper.toFormEntity(request.form()));

        if (rfq.getStatus() == RfqStatus.REJECTED) {
            rfq.setStatus(RfqStatus.DRAFT);
            rfq.setRejectionReason(null);
        }

        Rfq saved = rfqRepository.save(rfq);
        log.info("RFQ updated: {}", saved.getReferenceNumber());

        return rfqMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public RfqResponse submit(UUID id, String buyerEmail) {
        Rfq rfq = loadRfqOwnedByBuyer(id, buyerEmail);

        if (rfq.getStatus() != RfqStatus.DRAFT)
            throw new BusinessException("Only DRAFT RFQs can be submitted. Current status: " + rfq.getStatus());

        rfq.setStatus(RfqStatus.SUBMITTED);
        Rfq saved = rfqRepository.save(rfq);

        // Notifie tous les admins
        userRepository.findAllByRole(Role.ADMIN).forEach(admin ->
                notificationService.send(
                        admin,
                        NotificationType.RFQ_SUBMITTED,
                        "Nouveau RFQ soumis : " + saved.getReferenceNumber() + " — en attente de validation.",
                        saved.getId(),
                        "RFQ"
                )
        );

        log.info("RFQ submitted: {}", saved.getReferenceNumber());
        return rfqMapper.toResponse(saved);
    }
    @Override
    @Transactional
    public RfqResponse cancel(UUID id, String buyerEmail) {
        Rfq rfq = loadRfqOwnedByBuyer(id, buyerEmail);

        if (rfq.getStatus() == RfqStatus.AWARDED
                || rfq.getStatus() == RfqStatus.CLOSED
                || rfq.getStatus() == RfqStatus.CANCELLED) {
            throw new BusinessException("Cannot cancel an RFQ with status: " + rfq.getStatus());
        }

        rfq.setStatus(RfqStatus.CANCELLED);
        rfq.setClosedAt(LocalDateTime.now());

        Rfq saved = rfqRepository.save(rfq);

        // Notifie les admins
        userRepository.findAllByRole(Role.ADMIN).forEach(admin ->
                notificationService.send(
                        admin,
                        NotificationType.RFQ_REJECTED,
                        "Le RFQ " + saved.getReferenceNumber() + " a été annulé par le buyer.",
                        saved.getId(),
                        "RFQ"
                )
        );

        return rfqMapper.toResponse(saved);

    }

    // -------------------------------------------------------------------------
    // Admin state transitions
    // -------------------------------------------------------------------------

    @Override
    @Transactional
    public RfqResponse validate(UUID id, ValidateRfqRequest request, String adminEmail) {
        Rfq rfq = loadRfq(id);

        if (rfq.getStatus() != RfqStatus.SUBMITTED && rfq.getStatus() != RfqStatus.UNDER_ADMIN_REVIEW)
            throw new BusinessException("Only SUBMITTED or UNDER_ADMIN_REVIEW RFQs can be validated.");

        RfqStatus decision = request.decision();

        if (decision != RfqStatus.APPROVED && decision != RfqStatus.REJECTED)
            throw new BusinessException("Decision must be APPROVED or REJECTED");

        if (decision == RfqStatus.REJECTED &&
                (request.rejectionReason() == null || request.rejectionReason().isBlank()))
            throw new BusinessException("Rejection reason is required when rejecting an RFQ");

        User admin = loadUser(adminEmail);
        rfq.setStatus(decision);
        rfq.setValidatedBy(admin);
        rfq.setValidatedAt(LocalDateTime.now());
        rfq.setRejectionReason(request.rejectionReason());
        rfq.setAdminNotes(request.adminNotes());

        Rfq saved = rfqRepository.save(rfq);

        // Notifie le buyer
        if (decision == RfqStatus.APPROVED) {
            notificationService.send(
                    saved.getBuyer(),
                    NotificationType.RFQ_VALIDATED,
                    "Votre RFQ " + saved.getReferenceNumber() + " a été approuvé et sera publié prochainement.",
                    saved.getId(),
                    "RFQ"
            );
        } else {
            notificationService.send(
                    saved.getBuyer(),
                    NotificationType.RFQ_REJECTED,
                    "Votre RFQ " + saved.getReferenceNumber() + " a été rejeté. Raison : " + request.rejectionReason(),
                    saved.getId(),
                    "RFQ"
            );
        }

        log.info("RFQ {} {} by admin {}", rfq.getReferenceNumber(), decision, adminEmail);
        return rfqMapper.toResponse(saved);
    }

//    @Override
//    @Transactional
//    public RfqResponse publish(UUID id, String adminEmail) {
//        Rfq rfq = loadRfq(id);
//
//        if (rfq.getStatus() != RfqStatus.APPROVED)
//            throw new BusinessException("Only APPROVED RFQs can be published. Current status: " + rfq.getStatus());
//
//        rfq.setStatus(RfqStatus.PUBLISHED);
//        rfq.setPublishedAt(LocalDateTime.now());
//        Rfq saved = rfqRepository.save(rfq);
//
//        // Notifie le buyer
//        notificationService.send(
//                saved.getBuyer(),
//                NotificationType.RFQ_PUBLISHED,
//                "Votre RFQ " + saved.getReferenceNumber() + " est maintenant publié et visible par les fournisseurs.",
//                saved.getId(),
//                "RFQ"
//        );
//
//        log.info("RFQ {} published by admin {}", rfq.getReferenceNumber(), adminEmail);
//        return rfqMapper.toResponse(saved);
//    }

    @Override
    @Transactional
    public RfqResponse award(UUID id, String buyerEmail) {
        Rfq rfq = loadRfqOwnedByBuyer(id, buyerEmail);

        if (rfq.getStatus() != RfqStatus.PUBLISHED) {
            throw new BusinessException(
                    "Only PUBLISHED RFQs can be awarded. Current status: " + rfq.getStatus()
            );
        }

        rfq.setStatus(RfqStatus.AWARDED);
        rfq.setAwardedAt(LocalDateTime.now());

        Rfq saved = rfqRepository.save(rfq);
        log.info("RFQ {} awarded by buyer {}", rfq.getReferenceNumber(), buyerEmail);

        return rfqMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void delete(UUID id, String buyerEmail) {
        Rfq rfq = loadRfqOwnedByBuyer(id, buyerEmail);

        if (rfq.getStatus() != RfqStatus.DRAFT && rfq.getStatus() != RfqStatus.REJECTED) {
            throw new BusinessException(
                    "Only DRAFT or REJECTED RFQs can be deleted. Current status: " + rfq.getStatus()
            );
        }

        rfqRepository.delete(rfq);
        log.info("RFQ deleted: {}", rfq.getReferenceNumber());
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private Rfq loadRfq(UUID id) {
        return rfqRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ", "id", id));
    }

    private Rfq loadRfqOwnedByBuyer(UUID id, String buyerEmail) {
        Rfq rfq = loadRfq(id);
        if (!rfq.getBuyer().getEmail().equals(buyerEmail)) {
            throw new BusinessException("Access denied: RFQ does not belong to the current buyer");
        }
        return rfq;
    }

    private User loadUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
    }

    private String generateReferenceNumber() {
        String datePart   = LocalDateTime.now().format(REF_DATE_FORMAT);
        String uniquePart = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String candidate  = "RFQ-" + datePart + "-" + uniquePart;

        while (rfqRepository.existsByReferenceNumber(candidate)) {
            uniquePart = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            candidate  = "RFQ-" + datePart + "-" + uniquePart;
        }

        return candidate;
    }

    @Override
    @Transactional
    public RfqResponse publishToSupplier(UUID rfqId, UUID supplierId, String adminEmail) {
        Rfq rfq = loadRfq(rfqId);

        if (rfq.getStatus() != RfqStatus.APPROVED && rfq.getStatus() != RfqStatus.PUBLISHED) {
            throw new BusinessException("Only APPROVED RFQs can be published. Current status: " + rfq.getStatus());
        }

        User supplier = userRepository.findById(supplierId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", supplierId));

        if (supplier.getRole() != Role.SUPPLIER) {
            throw new BusinessException("Target user is not a supplier");
        }

        rfq.getTargetedSuppliers().add(supplier); // <-- ciblage réel
        rfq.setStatus(RfqStatus.PUBLISHED);
        if (rfq.getPublishedAt() == null) rfq.setPublishedAt(LocalDateTime.now());

        Rfq saved = rfqRepository.save(rfq);
        log.info("RFQ {} published to supplier {} by admin {}",
                saved.getReferenceNumber(), supplierId, adminEmail);

        // Notifie le buyer
        notificationService.send(
                saved.getBuyer(),
                NotificationType.RFQ_PUBLISHED,
                "Votre RFQ " + saved.getReferenceNumber() + " a été publié vers un fournisseur recommandé.",
                saved.getId(),
                "RFQ"
        );

        // Notifie le supplier ciblé
        notificationService.send(
                supplier,
                NotificationType.QUOTATION_RECEIVED,
                "Un RFQ vous a été assigné : " + saved.getReferenceNumber()
                        + " — " + saved.getTitle() + ". Vous pouvez soumettre une offre.",
                saved.getId(),
                "RFQ"
        );

        return rfqMapper.toResponse(saved);
    }


}