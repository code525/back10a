package freight.atexproject.service;

import freight.atexproject.dtos.*;
import freight.atexproject.enums.InquiryStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface InquiryService {

    InquiryResponse create(CreateInquiryRequest request, String buyerEmail);

    InquiryResponse findById(UUID id);

    InquiryResponse findByReferenceNumber(String referenceNumber);

    Page<InquirySummaryResponse> findMyInquiries(
            String buyerEmail, InquiryStatus status, String search, Pageable pageable
    );

    Page<InquirySummaryResponse> findAllForAdmin(
            InquiryStatus status, UUID buyerId, UUID productId, String search, Pageable pageable
    );

    // Inquiries forwarded to the calling supplier via their products
    Page<InquirySummaryResponse> findForwardedToMe(String supplierEmail, Pageable pageable);

    InquiryResponse update(UUID id, UpdateInquiryRequest request, String buyerEmail);

    InquiryResponse submit(UUID id, String buyerEmail);

    InquiryResponse cancel(UUID id, String buyerEmail);

    // Admin: approve or reject
    InquiryResponse validate(UUID id, ValidateInquiryRequest request, String adminEmail);

    // Admin: forward approved inquiry to product owner(s)
    InquiryResponse forwardToSuppliers(UUID id, String adminEmail);

    // Buyer: award a supplier (sets status AWARDED then CLOSED)
    InquiryResponse award(UUID id, String buyerEmail);

    void delete(UUID id, String userEmail);
}