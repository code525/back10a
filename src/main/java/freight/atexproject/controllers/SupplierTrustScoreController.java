package freight.atexproject.controllers;

import freight.atexproject.dtos.ApiResponse;
import freight.atexproject.dtos.SupplierTrustScoreResponse;
import freight.atexproject.service.SupplierTrustScoreService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/suppliers")
public class SupplierTrustScoreController {

    private final SupplierTrustScoreService trustScoreService;

    public SupplierTrustScoreController(SupplierTrustScoreService trustScoreService) {
        this.trustScoreService = trustScoreService;
    }

    @GetMapping("/{id}/trust-score")
    @PreAuthorize("hasAnyRole('ADMIN', 'BUYER', 'SUPPLIER')")
    public ResponseEntity<ApiResponse<SupplierTrustScoreResponse>> getTrustScore(@PathVariable UUID id) {
        SupplierTrustScoreResponse response = trustScoreService.computeTrustScore(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}