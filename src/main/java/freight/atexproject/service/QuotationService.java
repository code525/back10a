package freight.atexproject.service;

import freight.atexproject.dtos.*;
import freight.atexproject.enums.QuotationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.UUID;

public interface QuotationService {

    QuotationResponse create(CreateQuotationRequest request, String supplierEmail);

    QuotationResponse findById(UUID id, String requesterEmail);

    Page<QuotationSummaryResponse> findByInquiry(UUID inquiryId, String requesterEmail, QuotationStatus status, Pageable pageable);

    Page<QuotationSummaryResponse> findByRfq(UUID rfqId, String requesterEmail, QuotationStatus status, Pageable pageable);

    Page<QuotationSummaryResponse> findMyQuotations(String supplierEmail, QuotationStatus status, Pageable pageable);

    Page<QuotationSummaryResponse> findAllForAdmin(
            UUID inquiryId, UUID rfqId, UUID supplierId, QuotationStatus status, Pageable pageable
    );

    QuotationResponse update(UUID id, UpdateQuotationRequest request, String supplierEmail);

    QuotationResponse submit(UUID id, String supplierEmail);

    QuotationResponse withdraw(UUID id, String supplierEmail);

    // Buyer accepts or rejects; accepting one auto-rejects siblings and closes the parent
    QuotationResponse review(UUID id, ReviewQuotationRequest request, String buyerEmail);

    void delete(UUID id, String supplierEmail);


    QuotationResponse counterOffer(UUID quotationId, CounterOfferRequest request, String requesterEmail);
    QuotationResponse acceptNegotiation(UUID quotationId, String requesterEmail);
    QuotationResponse rejectNegotiation(UUID quotationId, RejectNegotiationRequest request, String requesterEmail);
    List<NegotiationResponse> getNegotiationHistory(UUID quotationId, String requesterEmail);
}