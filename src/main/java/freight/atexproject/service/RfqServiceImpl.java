package freight.atexproject.service;

import freight.atexproject.dtos.CreateRfqRequest;
import freight.atexproject.dtos.UpdateRfqRequest;
import freight.atexproject.dtos.RfqResponse;
import freight.atexproject.dtos.RfqSummaryResponse;
import freight.atexproject.entity.Rfq;
import freight.atexproject.entity.RfqItem;
import freight.atexproject.entity.User;
import freight.atexproject.enums.RfqPriority;
import freight.atexproject.enums.RfqStatus;
import freight.atexproject.exceptions.BusinessException;
import freight.atexproject.exceptions.ResourceNotFoundException;
import freight.atexproject.mapper.RfqMapper;
import freight.atexproject.repository.RfqRepository;
import freight.atexproject.repository.RfqSpecification;
import freight.atexproject.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@Slf4j
public class RfqServiceImpl implements RfqService {

    private static final DateTimeFormatter REF_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final RfqRepository rfqRepository;
    private final UserRepository userRepository;
    private final RfqMapper rfqMapper;

    public RfqServiceImpl(
            RfqRepository rfqRepository,
            UserRepository userRepository,
            RfqMapper rfqMapper
    ) {
        this.rfqRepository = rfqRepository;
        this.userRepository = userRepository;
        this.rfqMapper = rfqMapper;
    }

    @Override
    @Transactional
    public RfqResponse create(CreateRfqRequest request, String buyerEmail) {
        User buyer = userRepository.findByEmail(buyerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", buyerEmail));

        Rfq rfq = rfqMapper.toEntity(request);
        rfq.setBuyer(buyer);
        rfq.setReferenceNumber(generateReferenceNumber());

        attachItems(rfq, request.items().stream()
                .map(rfqMapper::toItemEntity)
                .toList());

        Rfq saved = rfqRepository.save(rfq);
        log.info("RFQ created: {} by buyer: {}", saved.getReferenceNumber(), buyerEmail);

        return rfqMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public RfqResponse findById(UUID id) {

        // 1. Récupération RFQ
        Rfq rfq = rfqRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ", "id", id));

        // 2. Utilisateur connecté
        String currentUser = SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();

        // 3. Rôles
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        boolean isAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        boolean isSupplier = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_SUPPLIER"));

        boolean isOwner = rfq.getBuyer().getEmail().equals(currentUser);

        // 4. RULE: DRAFT RFQ visible uniquement owner + admin
        if (rfq.getStatus() == RfqStatus.DRAFT) {
            if (!isOwner && !isAdmin) {
                throw new AccessDeniedException("RFQ not accessible");
            }
        }

        // 5. RULE: (optionnel mais recommandé) SUPPLIER restriction fine
        if (isSupplier && rfq.getStatus() == RfqStatus.DRAFT) {
            throw new AccessDeniedException("RFQ not published yet");
        }

        // 6. Mapping
        return rfqMapper.toResponse(rfq);
    }

//    @Override
//    @Transactional(readOnly = true)
//    public RfqResponse findById(UUID id) {
//        return rfqRepository.findById(id)
//                .map(rfqMapper::toResponse)
//                .orElseThrow(() -> new ResourceNotFoundException("RFQ", "id", id));
//    }

    @Override
    @Transactional(readOnly = true)
    public RfqResponse findByReferenceNumber(String referenceNumber) {
        return rfqRepository.findByReferenceNumber(referenceNumber)
                .map(rfqMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ", "referenceNumber", referenceNumber));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RfqSummaryResponse> findAllForAdmin(
            RfqStatus status,
            RfqPriority priority,
            UUID buyerId,
            String search,
            LocalDateTime deadlineBefore,
            Pageable pageable
    ) {
        // ✅ Nouveau
        return rfqRepository.findAll(
                RfqSpecification.forAdmin(status, priority, buyerId, search, deadlineBefore),
                pageable
        ).map(rfqMapper::toSummaryResponse);
    }


    @Override
    @Transactional(readOnly = true)
    public Page<RfqSummaryResponse> findAllForBuyer(
            String buyerEmail,
            RfqStatus status,
            RfqPriority priority,
            String search,
            Pageable pageable
    ) {
        User buyer = userRepository.findByEmail(buyerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", buyerEmail));

        // ❌ Ancien
        // return rfqRepository.findByBuyerWithFilters(buyer.getId(), status, priority, search, pageable)
        //         .map(rfqMapper::toSummaryResponse);

        // ✅ Nouveau
        return rfqRepository.findAll(
                RfqSpecification.forBuyer(buyer.getId(), status, priority, search),
                pageable
        ).map(rfqMapper::toSummaryResponse);
    }
    @Override
    @Transactional
    public RfqResponse update(UUID id, UpdateRfqRequest request, String buyerEmail) {
        Rfq rfq = findRfqOwnedByBuyer(id, buyerEmail);

        if (rfq.getStatus() != RfqStatus.DRAFT) {
            throw new BusinessException("Only DRAFT RFQs can be updated. Current status: " + rfq.getStatus());
        }

        rfqMapper.updateEntityFromRequest(rfq, request);

        if (request.items() != null && !request.items().isEmpty()) {
            rfq.getItems().clear();
            attachItems(rfq, request.items().stream()
                    .map(rfqMapper::toItemEntity)
                    .toList());
        }

        Rfq updated = rfqRepository.save(rfq);
        log.info("RFQ updated: {}", updated.getReferenceNumber());

        return rfqMapper.toResponse(updated);
    }

    @Override
    @Transactional
    public RfqResponse publish(UUID id, String buyerEmail) {
        Rfq rfq = findRfqOwnedByBuyer(id, buyerEmail);

        if (rfq.getStatus() != RfqStatus.DRAFT) {
            throw new BusinessException("Only DRAFT RFQs can be published. Current status: " + rfq.getStatus());
        }

        if (rfq.getItems().isEmpty()) {
            throw new BusinessException("Cannot publish an RFQ with no items");
        }

        if (rfq.getSubmissionDeadline().isBefore(LocalDateTime.now())) {
            throw new BusinessException("Cannot publish an RFQ with a past submission deadline");
        }

        rfq.setStatus(RfqStatus.PUBLISHED);
        rfq.setPublishedAt(LocalDateTime.now());

        Rfq published = rfqRepository.save(rfq);
        log.info("RFQ published: {}", published.getReferenceNumber());

        return rfqMapper.toResponse(published);
    }

    @Override
    @Transactional
    public RfqResponse close(UUID id, String buyerEmail) {
        Rfq rfq = findRfqOwnedByBuyer(id, buyerEmail);

        if (rfq.getStatus() != RfqStatus.PUBLISHED && rfq.getStatus() != RfqStatus.UNDER_REVIEW) {
            throw new BusinessException("Only PUBLISHED or UNDER_REVIEW RFQs can be closed. Current status: " + rfq.getStatus());
        }

        rfq.setStatus(RfqStatus.CLOSED);
        rfq.setClosedAt(LocalDateTime.now());

        Rfq closed = rfqRepository.save(rfq);
        log.info("RFQ closed: {}", closed.getReferenceNumber());

        return rfqMapper.toResponse(closed);
    }

    @Override
    @Transactional
    public RfqResponse cancel(UUID id, String buyerEmail) {
        Rfq rfq = findRfqOwnedByBuyer(id, buyerEmail);

        if (rfq.getStatus() == RfqStatus.AWARDED || rfq.getStatus() == RfqStatus.CANCELLED) {
            throw new BusinessException("Cannot cancel an RFQ with status: " + rfq.getStatus());
        }

        rfq.setStatus(RfqStatus.CANCELLED);
        rfq.setClosedAt(LocalDateTime.now());

        Rfq cancelled = rfqRepository.save(rfq);
        log.info("RFQ cancelled: {}", cancelled.getReferenceNumber());

        return rfqMapper.toResponse(cancelled);
    }

    @Override
    @Transactional
    public void delete(UUID id, String buyerEmail) {
        Rfq rfq = findRfqOwnedByBuyer(id, buyerEmail);

        if (rfq.getStatus() != RfqStatus.DRAFT) {
            throw new BusinessException("Only DRAFT RFQs can be deleted. Current status: " + rfq.getStatus());
        }

        rfqRepository.delete(rfq);
        log.info("RFQ deleted: {}", rfq.getReferenceNumber());
    }

    // --- Private helpers ---

    private Rfq findRfqOwnedByBuyer(UUID rfqId, String buyerEmail) {
        Rfq rfq = rfqRepository.findById(rfqId)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ", "id", rfqId));

        if (!rfq.getBuyer().getEmail().equals(buyerEmail)) {
            throw new BusinessException("Access denied: RFQ does not belong to the current user");
        }

        return rfq;
    }

    private void attachItems(Rfq rfq, List<RfqItem> items) {
        AtomicInteger counter = new AtomicInteger(1);
        items.forEach(item -> {
            item.setItemNumber(counter.getAndIncrement());
            rfq.addItem(item);
        });
    }

    private String generateReferenceNumber() {
        String datePart = LocalDateTime.now().format(REF_DATE_FORMAT);
        String uniquePart = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String candidate = "RFQ-" + datePart + "-" + uniquePart;

        // Retry on collision (extremely rare)
        while (rfqRepository.existsByReferenceNumber(candidate)) {
            uniquePart = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            candidate = "RFQ-" + datePart + "-" + uniquePart;
        }

        return candidate;
    }
}