package freight.atexproject.service;


import freight.atexproject.dtos.CreateRfqRequest;
import freight.atexproject.dtos.UpdateRfqRequest;
import freight.atexproject.dtos.RfqResponse;
import freight.atexproject.dtos.RfqSummaryResponse;
import freight.atexproject.enums.RfqPriority;
import freight.atexproject.enums.RfqStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.UUID;

public interface RfqService {

    RfqResponse create(CreateRfqRequest request, String buyerEmail);

    RfqResponse findById(UUID id);

    RfqResponse findByReferenceNumber(String referenceNumber);

    Page<RfqSummaryResponse> findAllForAdmin(
            RfqStatus status,
            RfqPriority priority,
            UUID buyerId,
            String search,
            LocalDateTime deadlineBefore,
            Pageable pageable
    );

    Page<RfqSummaryResponse> findAllForBuyer(
            String buyerEmail,
            RfqStatus status,
            RfqPriority priority,
            String search,
            Pageable pageable
    );

    RfqResponse update(UUID id, UpdateRfqRequest request, String buyerEmail);

    RfqResponse publish(UUID id, String buyerEmail);

    RfqResponse close(UUID id, String buyerEmail);

    RfqResponse cancel(UUID id, String buyerEmail);

    void delete(UUID id, String buyerEmail);
}