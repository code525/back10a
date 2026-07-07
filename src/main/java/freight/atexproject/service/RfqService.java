package freight.atexproject.service;


import freight.atexproject.dtos.*;
import freight.atexproject.enums.RfqPriority;
import freight.atexproject.enums.RfqStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface RfqService {

    RfqResponse create(CreateRfqRequest request, String buyerEmail);

    RfqResponse findById(UUID id, String callerEmail, String callerRole);

    RfqResponse findByReferenceNumber(String referenceNumber, String callerEmail, String callerRole);

    Page<RfqSummaryResponse> findAllForAdmin(
            RfqStatus status, RfqPriority priority, UUID buyerId, String search, Pageable pageable
    );

    Page<RfqSummaryResponse> findAllForBuyer(
            String buyerEmail, RfqStatus status, RfqPriority priority, String search, Pageable pageable
    );

    // Published RFQs visible to suppliers (for matching / browsing)
    Page<RfqSummaryResponse> findPublished(String supplierEmail, Pageable pageable);

    RfqResponse update(UUID id, UpdateRfqRequest request, String buyerEmail);

    RfqResponse submit(UUID id, String buyerEmail);

    RfqResponse cancel(UUID id, String buyerEmail);

    // Admin: approve or reject
    RfqResponse validate(UUID id, ValidateRfqRequest request, String adminEmail);

    // Admin: publish an approved RFQ (triggers AI matching downstream)
    //RfqResponse publish(UUID id, String adminEmail);

    // Buyer: award a supplier
    RfqResponse award(UUID id, String buyerEmail);

    void delete(UUID id, String buyerEmail);

    RfqResponse publishToSupplier(UUID rfqId, UUID supplierId, String adminEmail);
}