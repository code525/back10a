package freight.atexproject.controllers;


import freight.atexproject.dtos.*;
import freight.atexproject.enums.RfqPriority;
import freight.atexproject.enums.RfqStatus;
import freight.atexproject.service.RfqService;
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
@RequestMapping("/rfqs")
public class RfqController {

    private final RfqService rfqService;

    public RfqController(RfqService rfqService) {
        this.rfqService = rfqService;
    }

    @PostMapping
    @PreAuthorize("hasRole('BUYER')")
    public ResponseEntity<ApiResponse<RfqResponse>> create(
            @Valid @RequestBody CreateRfqRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        RfqResponse response = rfqService.create(request, userDetails.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "RFQ created successfully"));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'BUYER', 'SUPPLIER')")
    public ResponseEntity<ApiResponse<RfqResponse>> getById(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        String role = userDetails.getAuthorities().iterator().next().getAuthority();
        RfqResponse response = rfqService.findById(id, userDetails.getUsername(), role);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/reference/{referenceNumber}")
    @PreAuthorize("hasAnyRole('ADMIN', 'BUYER', 'SUPPLIER')")
    public ResponseEntity<ApiResponse<RfqResponse>> getByReferenceNumber(
            @PathVariable String referenceNumber,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        String role = userDetails.getAuthorities().iterator().next().getAuthority();
        RfqResponse response = rfqService.findByReferenceNumber(referenceNumber, userDetails.getUsername(), role);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<RfqSummaryResponse>>> getAllForAdmin(
            @RequestParam(required = false) RfqStatus status,
            @RequestParam(required = false) RfqPriority priority,
            @RequestParam(required = false) UUID buyerId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction sortDirection
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sortBy));
        Page<RfqSummaryResponse> rfqs = rfqService.findAllForAdmin(status, priority, buyerId, search, pageable);
        return ResponseEntity.ok(ApiResponse.success(rfqs));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('BUYER')")
    public ResponseEntity<ApiResponse<Page<RfqSummaryResponse>>> getMyRfqs(
            @RequestParam(required = false) RfqStatus status,
            @RequestParam(required = false) RfqPriority priority,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction sortDirection,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sortBy));
        Page<RfqSummaryResponse> rfqs = rfqService.findAllForBuyer(
                userDetails.getUsername(), status, priority, search, pageable
        );
        return ResponseEntity.ok(ApiResponse.success(rfqs));
    }

    // Suppliers: browse all published RFQs (used alongside matching)
    @GetMapping("/published")
    @PreAuthorize("hasRole('SUPPLIER')")
    public ResponseEntity<ApiResponse<Page<RfqSummaryResponse>>> getPublished(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction sortDirection
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sortBy));
        Page<RfqSummaryResponse> rfqs = rfqService.findPublished(pageable);
        return ResponseEntity.ok(ApiResponse.success(rfqs));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('BUYER')")
    public ResponseEntity<ApiResponse<RfqResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateRfqRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        RfqResponse response = rfqService.update(id, request, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "RFQ updated successfully"));
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasRole('BUYER')")
    public ResponseEntity<ApiResponse<RfqResponse>> submit(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        RfqResponse response = rfqService.submit(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "RFQ submitted for admin review"));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasRole('BUYER')")
    public ResponseEntity<ApiResponse<RfqResponse>> cancel(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        RfqResponse response = rfqService.cancel(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "RFQ cancelled successfully"));
    }

    @PostMapping("/{id}/validate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<RfqResponse>> validate(
            @PathVariable UUID id,
            @Valid @RequestBody ValidateRfqRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        RfqResponse response = rfqService.validate(id, request, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "RFQ validation processed"));
    }

    @PostMapping("/{id}/publish")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<RfqResponse>> publish(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        RfqResponse response = rfqService.publish(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "RFQ published successfully"));
    }

    @PostMapping("/{id}/award")
    @PreAuthorize("hasRole('BUYER')")
    public ResponseEntity<ApiResponse<RfqResponse>> award(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        RfqResponse response = rfqService.award(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Supplier awarded successfully"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('BUYER')")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        rfqService.delete(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(null, "RFQ deleted successfully"));
    }
}
/*
@RestController
@RequestMapping("/rfqs")
public class RfqController {

    private final RfqService rfqService;

    public RfqController(RfqService rfqService) {
        this.rfqService = rfqService;
    }

    @PostMapping
    @PreAuthorize("hasRole('BUYER')")
    public ResponseEntity<ApiResponse<RfqResponse>> create(
            @Valid @RequestBody CreateRfqRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        RfqResponse response = rfqService.create(request, userDetails.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "RFQ created successfully"));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'BUYER', 'SUPPLIER')")
    public ResponseEntity<ApiResponse<RfqResponse>> getById(@PathVariable UUID id) {
        RfqResponse response = rfqService.findById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/reference/{referenceNumber}")
    @PreAuthorize("hasAnyRole('ADMIN', 'BUYER', 'SUPPLIER')")
    public ResponseEntity<ApiResponse<RfqResponse>> getByReferenceNumber(
            @PathVariable String referenceNumber
    ) {
        RfqResponse response = rfqService.findByReferenceNumber(referenceNumber);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<RfqSummaryResponse>>> getAllForAdmin(
            @RequestParam(required = false) RfqStatus status,
            @RequestParam(required = false) RfqPriority priority,
            @RequestParam(required = false) UUID buyerId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime deadlineBefore,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction sortDirection
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sortBy));
        Page<RfqSummaryResponse> rfqs = rfqService.findAllForAdmin(
                status, priority, buyerId, search, deadlineBefore, pageable
        );
        return ResponseEntity.ok(ApiResponse.success(rfqs));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('BUYER')")
    public ResponseEntity<ApiResponse<Page<RfqSummaryResponse>>> getMyRfqs(
            @RequestParam(required = false) RfqStatus status,
            @RequestParam(required = false) RfqPriority priority,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction sortDirection,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sortBy));
        Page<RfqSummaryResponse> rfqs = rfqService.findAllForBuyer(
                userDetails.getUsername(), status, priority, search, pageable
        );
        return ResponseEntity.ok(ApiResponse.success(rfqs));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('BUYER')")
    public ResponseEntity<ApiResponse<RfqResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateRfqRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        RfqResponse response = rfqService.update(id, request, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "RFQ updated successfully"));
    }

    @PostMapping("/{id}/publish")
    @PreAuthorize("hasRole('BUYER')")
    public ResponseEntity<ApiResponse<RfqResponse>> publish(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        RfqResponse response = rfqService.publish(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "RFQ published successfully"));
    }

    @PostMapping("/{id}/close")
    @PreAuthorize("hasRole('BUYER')")
    public ResponseEntity<ApiResponse<RfqResponse>> close(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        RfqResponse response = rfqService.close(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "RFQ closed successfully"));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasRole('BUYER')")
    public ResponseEntity<ApiResponse<RfqResponse>> cancel(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        RfqResponse response = rfqService.cancel(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "RFQ cancelled successfully"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('BUYER')")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        rfqService.delete(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(null, "RFQ deleted successfully"));
    }
}*/