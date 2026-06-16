package freight.atexproject.service;

import freight.atexproject.dtos.AnswerInquiryRequest;
import freight.atexproject.dtos.CreateInquiryRequest;
import freight.atexproject.dtos.InquiryResponse;
import freight.atexproject.dtos.InquirySummaryResponse;
import freight.atexproject.entity.Inquiry;
import freight.atexproject.entity.Rfq;
import freight.atexproject.entity.User;
import freight.atexproject.enums.InquiryStatus;
import freight.atexproject.enums.InquiryType;
import freight.atexproject.enums.Role;
import freight.atexproject.enums.RfqStatus;
import freight.atexproject.exceptions.BusinessException;
import freight.atexproject.exceptions.ResourceNotFoundException;
import freight.atexproject.mapper.InquiryMapper;
import freight.atexproject.repository.InquiryRepository;
import freight.atexproject.repository.RfqRepository;
import freight.atexproject.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@Slf4j
public class InquiryServiceImpl implements InquiryService {

    private final InquiryRepository inquiryRepository;
    private final RfqRepository rfqRepository;
    private final UserRepository userRepository;
    private final InquiryMapper inquiryMapper;

    public InquiryServiceImpl(
            InquiryRepository inquiryRepository,
            RfqRepository rfqRepository,
            UserRepository userRepository,
            InquiryMapper inquiryMapper
    ) {
        this.inquiryRepository = inquiryRepository;
        this.rfqRepository = rfqRepository;
        this.userRepository = userRepository;
        this.inquiryMapper = inquiryMapper;
    }

    @Override
    @Transactional
    public InquiryResponse create(CreateInquiryRequest request, String supplierEmail) {
        User supplier = loadUser(supplierEmail);

        if (supplier.getRole() != Role.SUPPLIER) {
            throw new BusinessException("Only suppliers can submit inquiries");
        }

        Rfq rfq = rfqRepository.findById(request.rfqId())
                .orElseThrow(() -> new ResourceNotFoundException("RFQ", "id", request.rfqId()));

        if (rfq.getStatus() != RfqStatus.PUBLISHED && rfq.getStatus() != RfqStatus.UNDER_REVIEW) {
            throw new BusinessException("Inquiries can only be submitted for PUBLISHED or UNDER_REVIEW RFQs");
        }

        Inquiry inquiry = inquiryMapper.toEntity(request);
        inquiry.setRfq(rfq);
        inquiry.setSupplier(supplier);

        Inquiry saved = inquiryRepository.save(inquiry);
        log.info("Inquiry created by supplier {} on RFQ {}", supplierEmail, rfq.getReferenceNumber());

        return inquiryMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public InquiryResponse findById(UUID id, String requesterEmail) {
        Inquiry inquiry = loadInquiry(id);
        User requester = loadUser(requesterEmail);

        assertCanView(inquiry, requester);

        return inquiryMapper.toResponse(inquiry);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InquirySummaryResponse> findByRfqForAdmin(
            UUID rfqId, InquiryStatus status, InquiryType type, Pageable pageable
    ) {
        assertRfqExists(rfqId);
        return inquiryRepository.findByRfqWithFilters(rfqId, status, type, pageable)
                .map(inquiryMapper::toSummaryResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InquirySummaryResponse> findByRfqForSupplier(
            UUID rfqId, String supplierEmail, InquiryStatus status, InquiryType type, Pageable pageable
    ) {
        assertRfqExists(rfqId);
        User supplier = loadUser(supplierEmail);
        return inquiryRepository.findByRfqVisibleToSupplier(rfqId, supplier.getId(), status, type, pageable)
                .map(inquiryMapper::toSummaryResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InquirySummaryResponse> findByRfqForBuyer(
            UUID rfqId, String buyerEmail, InquiryStatus status, InquiryType type, Pageable pageable
    ) {
        Rfq rfq = rfqRepository.findById(rfqId)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ", "id", rfqId));

        if (!rfq.getBuyer().getEmail().equals(buyerEmail)) {
            throw new BusinessException("Access denied: RFQ does not belong to the current buyer");
        }

        return inquiryRepository.findByRfqWithFilters(rfqId, status, type, pageable)
                .map(inquiryMapper::toSummaryResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InquirySummaryResponse> findMyInquiries(
            String supplierEmail, InquiryStatus status, InquiryType type, Pageable pageable
    ) {
        User supplier = loadUser(supplierEmail);
        return inquiryRepository.findBySupplierWithFilters(supplier.getId(), status, type, pageable)
                .map(inquiryMapper::toSummaryResponse);
    }

    @Override
    @Transactional
    public InquiryResponse answer(UUID id, AnswerInquiryRequest request, String responderEmail) {
        Inquiry inquiry = loadInquiry(id);
        User responder = loadUser(responderEmail);

        boolean isBuyer = responder.getRole() == Role.BUYER
                && inquiry.getRfq().getBuyer().getEmail().equals(responderEmail);
        boolean isAdmin = responder.getRole() == Role.ADMIN;

        if (!isBuyer && !isAdmin) {
            throw new BusinessException("Only the RFQ owner (buyer) or an admin can answer inquiries");
        }

        if (inquiry.getStatus() == InquiryStatus.CLOSED) {
            throw new BusinessException("Cannot answer a closed inquiry");
        }

        inquiry.setAnswer(request.answer());
        inquiry.setIsPublic(request.isPublic());
        inquiry.setAnsweredBy(responder);
        inquiry.setAnsweredAt(LocalDateTime.now());
        inquiry.setStatus(InquiryStatus.ANSWERED);

        Inquiry answered = inquiryRepository.save(inquiry);
        log.info("Inquiry {} answered by {}", id, responderEmail);

        return inquiryMapper.toResponse(answered);
    }

    @Override
    @Transactional
    public InquiryResponse close(UUID id, String requesterEmail) {
        Inquiry inquiry = loadInquiry(id);
        User requester = loadUser(requesterEmail);

        boolean isOwner  = inquiry.getSupplier().getEmail().equals(requesterEmail);
        boolean isBuyer  = requester.getRole() == Role.BUYER
                && inquiry.getRfq().getBuyer().getEmail().equals(requesterEmail);
        boolean isAdmin  = requester.getRole() == Role.ADMIN;

        if (!isOwner && !isBuyer && !isAdmin) {
            throw new BusinessException("You are not authorized to close this inquiry");
        }

        if (inquiry.getStatus() == InquiryStatus.CLOSED) {
            throw new BusinessException("Inquiry is already closed");
        }

        inquiry.setStatus(InquiryStatus.CLOSED);
        Inquiry closed = inquiryRepository.save(inquiry);
        log.info("Inquiry {} closed by {}", id, requesterEmail);

        return inquiryMapper.toResponse(closed);
    }

    // --- Private helpers ---

    private Inquiry loadInquiry(UUID id) {
        return inquiryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Inquiry", "id", id));
    }

    private User loadUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
    }

    private void assertRfqExists(UUID rfqId) {
        if (!rfqRepository.existsById(rfqId)) {
            throw new ResourceNotFoundException("RFQ", "id", rfqId);
        }
    }

    private void assertCanView(Inquiry inquiry, User requester) {
        boolean isAdmin    = requester.getRole() == Role.ADMIN;
        boolean isOwner    = inquiry.getSupplier().getId().equals(requester.getId());
        boolean isBuyer    = requester.getRole() == Role.BUYER
                && inquiry.getRfq().getBuyer().getId().equals(requester.getId());
        boolean isPublic   = Boolean.TRUE.equals(inquiry.getIsPublic());

        if (!isAdmin && !isOwner && !isBuyer && !isPublic) {
            throw new BusinessException("Access denied: you are not authorized to view this inquiry");
        }
    }
}