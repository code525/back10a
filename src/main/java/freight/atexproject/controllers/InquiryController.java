package freight.atexproject.controllers;

import freight.atexproject.dtos.*;
import freight.atexproject.enums.InquiryStatus;
import freight.atexproject.service.InquiryService;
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
@RequestMapping("/inquiries")
public class InquiryController {

    private final InquiryService inquiryService;

    public InquiryController(InquiryService inquiryService) {
        this.inquiryService = inquiryService;
    }

    @PostMapping
    @PreAuthorize("hasRole('BUYER')")
    public ResponseEntity<ApiResponse<InquiryResponse>> create(
            @Valid @RequestBody CreateInquiryRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        InquiryResponse response = inquiryService.create(request, userDetails.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Inquiry created successfully"));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'BUYER', 'SUPPLIER')")
    public ResponseEntity<ApiResponse<InquiryResponse>> getById(@PathVariable UUID id) {
        InquiryResponse response = inquiryService.findById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/reference/{referenceNumber}")
    @PreAuthorize("hasAnyRole('ADMIN', 'BUYER', 'SUPPLIER')")
    public ResponseEntity<ApiResponse<InquiryResponse>> getByReference(
            @PathVariable String referenceNumber
    ) {
        InquiryResponse response = inquiryService.findByReferenceNumber(referenceNumber);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    // Buyer: own inquiries
    @GetMapping("/my")
    @PreAuthorize("hasRole('BUYER')")
    public ResponseEntity<ApiResponse<Page<InquirySummaryResponse>>> getMyInquiries(
            @RequestParam(required = false) InquiryStatus status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction sortDirection,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sortBy));
        Page<InquirySummaryResponse> result = inquiryService.findMyInquiries(
                userDetails.getUsername(), status, search, pageable
        );
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    // Admin: all inquiries
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<InquirySummaryResponse>>> getAll(
            @RequestParam(required = false) InquiryStatus status,
            @RequestParam(required = false) UUID buyerId,
            @RequestParam(required = false) UUID productId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction sortDirection
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sortBy));
        Page<InquirySummaryResponse> result = inquiryService.findAllForAdmin(
                status, buyerId, productId, search, pageable
        );
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    // Supplier: inquiries forwarded to them via their products
    @GetMapping("/forwarded-to-me")
    @PreAuthorize("hasRole('SUPPLIER')")
    public ResponseEntity<ApiResponse<Page<InquirySummaryResponse>>> getForwardedToMe(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction sortDirection,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sortBy));
        Page<InquirySummaryResponse> result = inquiryService.findForwardedToMe(
                userDetails.getUsername(), pageable
        );
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('BUYER', 'ADMIN')")
    public ResponseEntity<ApiResponse<InquiryResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateInquiryRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        InquiryResponse response = inquiryService.update(id, request, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Inquiry updated successfully"));
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAnyRole('BUYER', 'ADMIN')")
    public ResponseEntity<ApiResponse<InquiryResponse>> submit(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        InquiryResponse response = inquiryService.submit(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Inquiry submitted for admin review"));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('BUYER', 'ADMIN')")
    public ResponseEntity<ApiResponse<InquiryResponse>> cancel(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        InquiryResponse response = inquiryService.cancel(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Inquiry cancelled"));
    }

    @PostMapping("/{id}/validate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<InquiryResponse>> validate(
            @PathVariable UUID id,
            @Valid @RequestBody ValidateInquiryRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        InquiryResponse response = inquiryService.validate(id, request, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Inquiry validation processed"));
    }

    @PostMapping("/{id}/forward")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<InquiryResponse>> forwardToSuppliers(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        InquiryResponse response = inquiryService.forwardToSuppliers(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Inquiry forwarded to suppliers"));
    }

    @PostMapping("/{id}/award")
    @PreAuthorize("hasAnyRole('BUYER', 'ADMIN')")
    public ResponseEntity<ApiResponse<InquiryResponse>> award(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        InquiryResponse response = inquiryService.award(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Supplier awarded successfully"));
    }
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('BUYER', 'ADMIN')")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        inquiryService.delete(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(null, "Inquiry deleted successfully"));
    }
}