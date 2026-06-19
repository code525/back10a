package freight.atexproject.controllers;

import freight.atexproject.dtos.*;
import freight.atexproject.enums.ValidationStatus;
import freight.atexproject.enums.ValidationType;
import freight.atexproject.service.AdminValidationService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/validations")
public class AdminValidationController {

    private final AdminValidationService validationService;

    public AdminValidationController(AdminValidationService validationService) {
        this.validationService = validationService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'BUYER', 'SUPPLIER')")
    public ResponseEntity<ApiResponse<ValidationResponse>> create(
            @Valid @RequestBody CreateValidationRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        ValidationResponse response = validationService.create(request, userDetails.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Validation request submitted successfully"));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ValidationResponse>> getById(@PathVariable UUID id) {
        ValidationResponse response = validationService.findById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<ValidationSummaryResponse>>> getAll(
            @RequestParam(required = false) ValidationStatus status,
            @RequestParam(required = false) ValidationType type,
            @RequestParam(required = false) UUID targetId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction sortDirection
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sortBy));
        Page<ValidationSummaryResponse> result = validationService.findAll(
                status, type, targetId, search, pageable
        );
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/my-requests")
    @PreAuthorize("hasAnyRole('ADMIN', 'BUYER', 'SUPPLIER')")
    public ResponseEntity<ApiResponse<Page<ValidationSummaryResponse>>> getMyRequests(
            @RequestParam(required = false) ValidationStatus status,
            @RequestParam(required = false) ValidationType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction sortDirection,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sortBy));
        Page<ValidationSummaryResponse> result = validationService.findMyRequests(
                userDetails.getUsername(), status, type, pageable
        );
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/assigned-to-me")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<ValidationSummaryResponse>>> getAssignedToMe(
            @RequestParam(required = false) ValidationStatus status,
            @RequestParam(required = false) ValidationType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction sortDirection,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sortBy));
        Page<ValidationSummaryResponse> result = validationService.findAssignedToMe(
                userDetails.getUsername(), status, type, pageable
        );
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ValidationResponse>> assign(
            @PathVariable UUID id,
            @RequestParam UUID validatorId,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        ValidationResponse response = validationService.assign(id, validatorId, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Validation assigned successfully"));
    }

    @PostMapping("/{id}/process")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ValidationResponse>> process(
            @PathVariable UUID id,
            @Valid @RequestBody ProcessValidationRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        ValidationResponse response = validationService.process(id, request, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Validation processed successfully"));
    }
}