package freight.atexproject.service;

import freight.atexproject.dtos.*;
import freight.atexproject.enums.ValidationType;
import freight.atexproject.enums.ValidationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface AdminValidationService {

    ValidationResponse create(CreateValidationRequest request, String requesterEmail);

    ValidationResponse findById(UUID id);

    Page<ValidationSummaryResponse> findAll(
            ValidationStatus status,
            ValidationType type,
            UUID targetId,
            String search,
            Pageable pageable
    );

    Page<ValidationSummaryResponse> findMyRequests(
            String requesterEmail,
            ValidationStatus status,
            ValidationType type,
            Pageable pageable
    );

    Page<ValidationSummaryResponse> findAssignedToMe(
            String adminEmail,
            ValidationStatus status,
            ValidationType type,
            Pageable pageable
    );

    ValidationResponse assign(UUID id, UUID validatorId, String adminEmail);

    ValidationResponse process(UUID id, ProcessValidationRequest request, String adminEmail);
}