package freight.atexproject.controllers;

import freight.atexproject.dtos.*;
import freight.atexproject.enums.InquiryStatus;
import freight.atexproject.service.InquiryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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

@Tag(name = "Inquiry", description = "Demande de devis liée à un produit du catalogue : DRAFT → SUBMITTED → APPROVED → FORWARDED_TO_SUPPLIERS → AWARDED")
@RestController
@RequestMapping("/inquiries")
public class InquiryController {

    private final InquiryService inquiryService;

    public InquiryController(InquiryService inquiryService) {
        this.inquiryService = inquiryService;
    }

    @Operation(summary = "Créer une Inquiry (brouillon)", description = "Le buyer crée une demande de devis liée à un produit précis du catalogue, en statut DRAFT.")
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

    @Operation(summary = "Détail d'une Inquiry par ID")
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'BUYER', 'SUPPLIER')")
    public ResponseEntity<ApiResponse<InquiryResponse>> getById(@PathVariable UUID id) {
        InquiryResponse response = inquiryService.findById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Détail d'une Inquiry par référence")
    @GetMapping("/reference/{referenceNumber}")
    @PreAuthorize("hasAnyRole('ADMIN', 'BUYER', 'SUPPLIER')")
    public ResponseEntity<ApiResponse<InquiryResponse>> getByReference(
            @PathVariable String referenceNumber
    ) {
        InquiryResponse response = inquiryService.findByReferenceNumber(referenceNumber);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Mes Inquiries (buyer)", description = "Liste paginée des Inquiries créées par le buyer authentifié.")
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

    @Operation(summary = "Lister toutes les Inquiries (admin)", description = "Vue d'ensemble paginée, filtrable par statut, buyer, produit et recherche textuelle.")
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

    @Operation(summary = "Inquiries transmises au fournisseur", description = "Liste les Inquiries forwardées au fournisseur authentifié via ses produits.")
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

    @Operation(summary = "Modifier une Inquiry")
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

    @Operation(summary = "Soumettre l'Inquiry pour validation admin", description = "Passe l'Inquiry de DRAFT à SUBMITTED.")
    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAnyRole('BUYER', 'ADMIN')")
    public ResponseEntity<ApiResponse<InquiryResponse>> submit(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        InquiryResponse response = inquiryService.submit(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Inquiry submitted for admin review"));
    }

    @Operation(summary = "Annuler une Inquiry")
    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('BUYER', 'ADMIN')")
    public ResponseEntity<ApiResponse<InquiryResponse>> cancel(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        InquiryResponse response = inquiryService.cancel(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Inquiry cancelled"));
    }

    @Operation(summary = "Valider ou rejeter une Inquiry (admin)", description = "APPROVED ou REJECTED avec motif obligatoire en cas de rejet.")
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

    @Operation(summary = "Transmettre l'Inquiry au fournisseur", description = "Après approbation admin, transmet l'Inquiry au fournisseur propriétaire du produit concerné (FORWARDED_TO_SUPPLIERS).")
    @PostMapping("/{id}/forward")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<InquiryResponse>> forwardToSuppliers(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        InquiryResponse response = inquiryService.forwardToSuppliers(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Inquiry forwarded to suppliers"));
    }

    @Operation(summary = "Attribuer l'Inquiry au fournisseur retenu", description = "Déclenché après acceptation finale d'une quotation par le buyer.")
    @PostMapping("/{id}/award")
    @PreAuthorize("hasAnyRole('BUYER', 'ADMIN')")
    public ResponseEntity<ApiResponse<InquiryResponse>> award(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        InquiryResponse response = inquiryService.award(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Supplier awarded successfully"));
    }

    @Operation(summary = "Supprimer une Inquiry")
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