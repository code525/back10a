package freight.atexproject.controllers;

import freight.atexproject.dtos.*;
import freight.atexproject.enums.QuotationStatus;
import freight.atexproject.service.QuotationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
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

import java.util.List;
import java.util.UUID;

// @Tag : regroupe tous les endpoints de cette classe sous une section
// "Quotations" dans l'UI Swagger, avec une description visible en haut de section.
@Tag(name = "Quotations", description = "Soumission d'offres, cycle de vie (submit/withdraw/review) et négociation buyer/supplier")
@RestController
@RequestMapping("/quotations")
public class QuotationController {

    private final QuotationService quotationService;

    public QuotationController(QuotationService quotationService) {
        this.quotationService = quotationService;
    }

    // @Operation : titre + description de CET endpoint précis dans l'UI.
    @Operation(summary = "Créer une quotation (brouillon)", description = "Le fournisseur crée une offre en statut DRAFT, liée à une Inquiry ou un RFQ.")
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

    @Operation(summary = "Détail d'une quotation par ID")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Quotation trouvée"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Quotation introuvable ou non accessible")
    })
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'BUYER', 'SUPPLIER')")
    public ResponseEntity<ApiResponse<QuotationResponse>> getById(
            @Parameter(description = "ID de la quotation") @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        QuotationResponse response = quotationService.findById(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Lister toutes les quotations (admin)", description = "Vue d'ensemble paginée et filtrable, réservée à l'ADMIN.")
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

    @Operation(summary = "Quotations reçues pour une Inquiry", description = "Accessible au buyer propriétaire de l'Inquiry, ou à l'admin.")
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

    @Operation(summary = "Quotations reçues pour un RFQ", description = "Accessible au buyer propriétaire du RFQ, ou à l'admin.")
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

    @Operation(summary = "Mes quotations (fournisseur)", description = "Liste paginée des offres soumises par le fournisseur authentifié.")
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

    @Operation(summary = "Modifier une quotation (DRAFT uniquement)")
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

    @Operation(summary = "Soumettre une quotation", description = "Passe la quotation de DRAFT à SUBMITTED, visible par le buyer.")
    @PostMapping("/{id}/submit")
    @PreAuthorize("hasRole('SUPPLIER')")
    public ResponseEntity<ApiResponse<QuotationResponse>> submit(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        QuotationResponse response = quotationService.submit(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Quotation submitted successfully"));
    }

    @Operation(summary = "Retirer une quotation soumise")
    @PostMapping("/{id}/withdraw")
    @PreAuthorize("hasRole('SUPPLIER')")
    public ResponseEntity<ApiResponse<QuotationResponse>> withdraw(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        QuotationResponse response = quotationService.withdraw(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Quotation withdrawn successfully"));
    }

    @Operation(
            summary = "Accepter ou rejeter une quotation (première réponse)",
            description = "Réservé au buyer. Ne sert que pour la toute première décision sur une offre SUBMITTED, avant toute négociation."
    )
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

    @Operation(summary = "Supprimer une quotation (DRAFT uniquement)")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SUPPLIER')")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        quotationService.delete(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(null, "Quotation deleted successfully"));
    }

    @Operation(
            summary = "Envoyer une contre-proposition",
            description = "Le buyer ou le fournisseur (selon à qui c'est le tour) soumet une nouvelle proposition de prix/conditions. Passe la quotation en NEGOTIATING."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Contre-offre enregistrée"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Ce n'est pas le tour de l'appelant, ou données invalides")
    })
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

    @Operation(summary = "Accepter la dernière proposition adverse", description = "Clôt la négociation par une attribution (ACCEPTED).")
    @PostMapping("/{id}/negotiation/accept")
    @PreAuthorize("hasAnyRole('BUYER', 'SUPPLIER')")
    public ResponseEntity<ApiResponse<QuotationResponse>> acceptNegotiation(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        QuotationResponse response = quotationService.acceptNegotiation(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Negotiation accepted"));
    }

    @Operation(summary = "Rejeter/clore la négociation", description = "Rejet définitif (REJECTED), avec raison optionnelle.")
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

    @Operation(summary = "Historique complet de la négociation", description = "Fil de discussion horodaté des contre-propositions successives.")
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