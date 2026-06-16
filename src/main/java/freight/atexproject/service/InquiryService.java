package freight.atexproject.service;

import freight.atexproject.dtos.AnswerInquiryRequest;
import freight.atexproject.dtos.CreateInquiryRequest;
import freight.atexproject.dtos.InquiryResponse;
import freight.atexproject.dtos.InquirySummaryResponse;
import freight.atexproject.enums.InquiryStatus;
import freight.atexproject.enums.InquiryType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface InquiryService {

    InquiryResponse create(CreateInquiryRequest request, String supplierEmail);

    InquiryResponse findById(UUID id, String requesterEmail);

    Page<InquirySummaryResponse> findByRfqForAdmin(
            UUID rfqId,
            InquiryStatus status,
            InquiryType type,
            Pageable pageable
    );

    Page<InquirySummaryResponse> findByRfqForSupplier(
            UUID rfqId,
            String supplierEmail,
            InquiryStatus status,
            InquiryType type,
            Pageable pageable
    );

    Page<InquirySummaryResponse> findByRfqForBuyer(
            UUID rfqId,
            String buyerEmail,
            InquiryStatus status,
            InquiryType type,
            Pageable pageable
    );

    Page<InquirySummaryResponse> findMyInquiries(
            String supplierEmail,
            InquiryStatus status,
            InquiryType type,
            Pageable pageable
    );

    InquiryResponse answer(UUID id, AnswerInquiryRequest request, String responderEmail);

    InquiryResponse close(UUID id, String requesterEmail);
}