package freight.atexproject.controllers;

import freight.atexproject.dtos.AnswerInquiryRequest;
import freight.atexproject.dtos.CreateInquiryRequest;
import freight.atexproject.dtos.ApiResponse;
import freight.atexproject.dtos.InquiryResponse;
import freight.atexproject.dtos.InquirySummaryResponse;
import freight.atexproject.enums.InquiryStatus;
import freight.atexproject.enums.InquiryType;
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
    @PreAuthorize("hasRole('SUPPLIER')")
    public ResponseEntity<ApiResponse<InquiryResponse>> create(
            @Valid @RequestBody CreateInquiryRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        InquiryResponse response = inquiryService.create(request, userDetails.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Inquiry submitted successfully"));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'BUYER', 'SUPPLIER')")
    public ResponseEntity<ApiResponse<InquiryResponse>> getById(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        InquiryResponse response = inquiryService.findById(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    // Admin — all inquiries for an RFQ
    @GetMapping("/admin/rfq/{rfqId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<InquirySummaryResponse>>> getByRfqForAdmin(
            @PathVariable UUID rfqId,
            @RequestParam(required = false) InquiryStatus status,
            @RequestParam(required = false) InquiryType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction sortDirection
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sortBy));
        Page<InquirySummaryResponse> result = inquiryService.findByRfqForAdmin(rfqId, status, type, pageable);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    // Buyer — all inquiries on their own RFQ
    @GetMapping("/buyer/rfq/{rfqId}")
    @PreAuthorize("hasRole('BUYER')")
    public ResponseEntity<ApiResponse<Page<InquirySummaryResponse>>> getByRfqForBuyer(
            @PathVariable UUID rfqId,
            @RequestParam(required = false) InquiryStatus status,
            @RequestParam(required = false) InquiryType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction sortDirection,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sortBy));
        Page<InquirySummaryResponse> result = inquiryService.findByRfqForBuyer(
                rfqId, userDetails.getUsername(), status, type, pageable
        );
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    // Supplier — own + public inquiries for an RFQ
    @GetMapping("/supplier/rfq/{rfqId}")
    @PreAuthorize("hasRole('SUPPLIER')")
    public ResponseEntity<ApiResponse<Page<InquirySummaryResponse>>> getByRfqForSupplier(
            @PathVariable UUID rfqId,
            @RequestParam(required = false) InquiryStatus status,
            @RequestParam(required = false) InquiryType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction sortDirection,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sortBy));
        Page<InquirySummaryResponse> result = inquiryService.findByRfqForSupplier(
                rfqId, userDetails.getUsername(), status, type, pageable
        );
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    // Supplier — all their own inquiries across all RFQs
    @GetMapping("/my")
    @PreAuthorize("hasRole('SUPPLIER')")
    public ResponseEntity<ApiResponse<Page<InquirySummaryResponse>>> getMyInquiries(
            @RequestParam(required = false) InquiryStatus status,
            @RequestParam(required = false) InquiryType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction sortDirection,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sortBy));
        Page<InquirySummaryResponse> result = inquiryService.findMyInquiries(
                userDetails.getUsername(), status, type, pageable
        );
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @PostMapping("/{id}/answer")
    @PreAuthorize("hasAnyRole('ADMIN', 'BUYER')")
    public ResponseEntity<ApiResponse<InquiryResponse>> answer(
            @PathVariable UUID id,
            @Valid @RequestBody AnswerInquiryRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        InquiryResponse response = inquiryService.answer(id, request, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Inquiry answered successfully"));
    }

    @PostMapping("/{id}/close")
    @PreAuthorize("hasAnyRole('ADMIN', 'BUYER', 'SUPPLIER')")
    public ResponseEntity<ApiResponse<InquiryResponse>> close(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        InquiryResponse response = inquiryService.close(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Inquiry closed successfully"));
    }
}