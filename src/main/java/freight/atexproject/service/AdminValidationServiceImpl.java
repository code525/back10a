package freight.atexproject.service;

import freight.atexproject.dtos.*;
import freight.atexproject.entity.AdminValidation;
import freight.atexproject.entity.User;
import freight.atexproject.enums.*;
import freight.atexproject.exceptions.*;
import freight.atexproject.mapper.AdminValidationMapper;
import freight.atexproject.repository.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
public class AdminValidationServiceImpl implements AdminValidationService {

    private final AdminValidationRepository validationRepository;
    private final UserRepository            userRepository;
    private final AdminValidationMapper validationMapper;

    public AdminValidationServiceImpl(
            AdminValidationRepository validationRepository,
            UserRepository userRepository,
            AdminValidationMapper validationMapper
    ) {
        this.validationRepository = validationRepository;
        this.userRepository       = userRepository;
        this.validationMapper     = validationMapper;
    }

    // -------------------------------------------------------------------------
    // Create
    // -------------------------------------------------------------------------

    @Override
    @Transactional
    public ValidationResponse create(CreateValidationRequest request, String requesterEmail) {
        User requester = loadUser(requesterEmail);

        boolean alreadyPending = validationRepository.existsByTargetIdAndTypeAndStatusIn(
                request.targetId(),
                request.type(),
                List.of(ValidationStatus.PENDING, ValidationStatus.REVISION_REQUESTED)
        );

        if (alreadyPending) {
            throw new BusinessException(
                    "A pending validation already exists for this target with type: " + request.type()
            );
        }

        AdminValidation validation = AdminValidation.builder()
                .type(request.type())
                .targetId(request.targetId())
                .targetReference(request.targetReference())
                .subject(request.subject())
                .description(request.description())
                .requester(requester)
                .dueDate(request.dueDate())
                .status(ValidationStatus.PENDING)
                .build();

        AdminValidation saved = validationRepository.save(validation);
        log.info("Validation request created: type={}, target={}, by={}",
                saved.getType(), saved.getTargetReference(), requesterEmail);

        return validationMapper.toResponse(saved);
    }

    // -------------------------------------------------------------------------
    // Read
    // -------------------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public ValidationResponse findById(UUID id) {
        return validationRepository.findById(id)
                .map(validationMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("AdminValidation", "id", id));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ValidationSummaryResponse> findAll(
            ValidationStatus status,
            ValidationType type,
            UUID targetId,
            String search,
            Pageable pageable
    ) {
        return validationRepository.findAllWithFilters(status, type, targetId, search, pageable)
                .map(validationMapper::toSummaryResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ValidationSummaryResponse> findMyRequests(
            String requesterEmail,
            ValidationStatus status,
            ValidationType type,
            Pageable pageable
    ) {
        User requester = loadUser(requesterEmail);
        return validationRepository.findByRequesterWithFilters(requester.getId(), status, type, pageable)
                .map(validationMapper::toSummaryResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ValidationSummaryResponse> findAssignedToMe(
            String adminEmail,
            ValidationStatus status,
            ValidationType type,
            Pageable pageable
    ) {
        User admin = loadUser(adminEmail);
        return validationRepository.findByValidatorWithFilters(admin.getId(), status, type, pageable)
                .map(validationMapper::toSummaryResponse);
    }

    // -------------------------------------------------------------------------
    // State transitions
    // -------------------------------------------------------------------------

    @Override
    @Transactional
    public ValidationResponse assign(UUID id, UUID validatorId, String adminEmail) {
        AdminValidation validation = loadValidation(id);

        if (validation.getStatus() != ValidationStatus.PENDING
                && validation.getStatus() != ValidationStatus.REVISION_REQUESTED) {
            throw new BusinessException(
                    "Only PENDING or REVISION_REQUESTED validations can be assigned. Current status: "
                            + validation.getStatus()
            );
        }

        User validator = userRepository.findById(validatorId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", validatorId));

        if (validator.getRole() != Role.ADMIN) {
            throw new BusinessException("Validator must be an ADMIN user");
        }

        validation.setValidator(validator);

        AdminValidation saved = validationRepository.save(validation);
        log.info("Validation {} assigned to admin {}", id, validator.getEmail());

        return validationMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public ValidationResponse process(UUID id, ProcessValidationRequest request, String adminEmail) {
        AdminValidation validation = loadValidation(id);
        User admin = loadUser(adminEmail);

        if (admin.getRole() != Role.ADMIN) {
            throw new BusinessException("Only admins can process validations");
        }

        if (validation.getStatus() != ValidationStatus.PENDING
                && validation.getStatus() != ValidationStatus.REVISION_REQUESTED) {
            throw new BusinessException(
                    "Only PENDING or REVISION_REQUESTED validations can be processed. Current status: "
                            + validation.getStatus()
            );
        }

        ValidationStatus decision = request.decision();

        if (decision != ValidationStatus.APPROVED
                && decision != ValidationStatus.REJECTED
                && decision != ValidationStatus.REVISION_REQUESTED) {
            throw new BusinessException("Decision must be APPROVED, REJECTED, or REVISION_REQUESTED");
        }

        if (decision == ValidationStatus.REJECTED
                && (request.adminNotes() == null || request.adminNotes().isBlank())) {
            throw new BusinessException("Admin notes are required when rejecting a validation");
        }

        if (decision == ValidationStatus.REVISION_REQUESTED
                && (request.revisionInstructions() == null || request.revisionInstructions().isBlank())) {
            throw new BusinessException("Revision instructions are required when requesting a revision");
        }

        validation.setStatus(decision);
        validation.setValidator(admin);
        validation.setAdminNotes(request.adminNotes());
        validation.setRevisionInstructions(request.revisionInstructions());
        validation.setValidatedAt(
                decision != ValidationStatus.REVISION_REQUESTED ? LocalDateTime.now() : null
        );

        AdminValidation saved = validationRepository.save(validation);
        log.info("Validation {} processed with decision {} by admin {}", id, decision, adminEmail);

        return validationMapper.toResponse(saved);
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private AdminValidation loadValidation(UUID id) {
        return validationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("AdminValidation", "id", id));
    }

    private User loadUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
    }
}