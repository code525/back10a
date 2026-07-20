package freight.atexproject.controllers;

import freight.atexproject.dtos.*;
import freight.atexproject.enums.QuotationStatus;
import freight.atexproject.service.QuotationService;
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

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/quotations")
public class QuotationController {

    private final QuotationService quotationService;

    public QuotationController(QuotationService quotationService) {
        this.quotationService = quotationService;
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPPLIER')")
    public ResponseEntity<ApiResponse<QuotationResponse>> create(
            @Valid @RequestBody CreateQuotationRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        QuotationResponse response = quotationService.create(request, userDetails.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Quotation created successfully"));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'BUYER', 'SUPPLIER')")
    public ResponseEntity<ApiResponse<QuotationResponse>> getById(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        QuotationResponse response = quotationService.findById(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<QuotationSummaryResponse>>> getAllForAdmin(
            @RequestParam(required = false) UUID inquiryId,
            @RequestParam(required = false) UUID rfqId,
            @RequestParam(required = false) UUID supplierId,
            @RequestParam(required = false) QuotationStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction sortDirection
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sortBy));
        Page<QuotationSummaryResponse> result = quotationService.findAllForAdmin(
                inquiryId, rfqId, supplierId, status, pageable
        );
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    // Buyer/Admin: quotations received for a specific Inquiry
    @GetMapping("/by-inquiry/{inquiryId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'BUYER')")
    public ResponseEntity<ApiResponse<Page<QuotationSummaryResponse>>> getByInquiry(
            @PathVariable UUID inquiryId,
            @RequestParam(required = false) QuotationStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction sortDirection,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sortBy));
        Page<QuotationSummaryResponse> result = quotationService.findByInquiry(
                inquiryId, userDetails.getUsername(), status, pageable
        );
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    // Buyer/Admin: quotations received for a specific RFQ
    @GetMapping("/by-rfq/{rfqId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'BUYER')")
    public ResponseEntity<ApiResponse<Page<QuotationSummaryResponse>>> getByRfq(
            @PathVariable UUID rfqId,
            @RequestParam(required = false) QuotationStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction sortDirection,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sortBy));
        Page<QuotationSummaryResponse> result = quotationService.findByRfq(
                rfqId, userDetails.getUsername(), status, pageable
        );
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('SUPPLIER')")
    public ResponseEntity<ApiResponse<Page<QuotationSummaryResponse>>> getMyQuotations(
            @RequestParam(required = false) QuotationStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction sortDirection,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sortBy));
        Page<QuotationSummaryResponse> result = quotationService.findMyQuotations(
                userDetails.getUsername(), status, pageable
        );
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SUPPLIER')")
    public ResponseEntity<ApiResponse<QuotationResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateQuotationRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        QuotationResponse response = quotationService.update(id, request, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Quotation updated successfully"));
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasRole('SUPPLIER')")
    public ResponseEntity<ApiResponse<QuotationResponse>> submit(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        QuotationResponse response = quotationService.submit(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Quotation submitted successfully"));
    }

    @PostMapping("/{id}/withdraw")
    @PreAuthorize("hasRole('SUPPLIER')")
    public ResponseEntity<ApiResponse<QuotationResponse>> withdraw(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        QuotationResponse response = quotationService.withdraw(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Quotation withdrawn successfully"));
    }

    // Buyer only — admin does not review quotations per business rules
    @PostMapping("/{id}/review")
    @PreAuthorize("hasRole('BUYER')")
    public ResponseEntity<ApiResponse<QuotationResponse>> review(
            @PathVariable UUID id,
            @Valid @RequestBody ReviewQuotationRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        QuotationResponse response = quotationService.review(id, request, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Quotation reviewed successfully"));
    }
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SUPPLIER')")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        quotationService.delete(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(null, "Quotation deleted successfully"));
    }

    @PostMapping("/{id}/counter-offer")
    @PreAuthorize("hasAnyRole('BUYER', 'SUPPLIER')")
    public ResponseEntity<ApiResponse<QuotationResponse>> counterOffer(
            @PathVariable UUID id,
            @Valid @RequestBody CounterOfferRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        QuotationResponse response = quotationService.counterOffer(id, request, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Counter-offer submitted"));
    }

    @PostMapping("/{id}/negotiation/accept")
    @PreAuthorize("hasAnyRole('BUYER', 'SUPPLIER')")
    public ResponseEntity<ApiResponse<QuotationResponse>> acceptNegotiation(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        QuotationResponse response = quotationService.acceptNegotiation(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Negotiation accepted"));
    }

    @PostMapping("/{id}/negotiation/reject")
    @PreAuthorize("hasAnyRole('BUYER', 'SUPPLIER')")
    public ResponseEntity<ApiResponse<QuotationResponse>> rejectNegotiation(
            @PathVariable UUID id,
            @Valid @RequestBody RejectNegotiationRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        QuotationResponse response = quotationService.rejectNegotiation(id, request, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Negotiation rejected"));
    }

    @GetMapping("/{id}/negotiations")
    @PreAuthorize("hasAnyRole('ADMIN', 'BUYER', 'SUPPLIER')")
    public ResponseEntity<ApiResponse<List<NegotiationResponse>>> getNegotiations(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        List<NegotiationResponse> response = quotationService.getNegotiationHistory(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}