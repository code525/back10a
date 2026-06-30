package freight.atexproject.controllers;

import freight.atexproject.dtos.*;
import freight.atexproject.service.SupplierProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/supplier-profiles")
@RequiredArgsConstructor
public class SupplierProfileController {

    private final SupplierProfileService supplierProfileService;

    @PostMapping
    @PreAuthorize("hasRole('SUPPLIER')")
    public ResponseEntity<ApiResponse<SupplierProfileResponse>> create(
            @Valid @RequestBody CreateSupplierProfileRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        SupplierProfileResponse response = supplierProfileService.create(request, userDetails.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Profile created successfully"));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('SUPPLIER')")
    public ResponseEntity<ApiResponse<SupplierProfileResponse>> getMyProfile(
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        SupplierProfileResponse response = supplierProfileService.findBySupplier(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'BUYER')")
    public ResponseEntity<ApiResponse<SupplierProfileResponse>> getById(@PathVariable UUID id) {
        SupplierProfileResponse response = supplierProfileService.findById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<SupplierProfileResponse>>> getAll() {
        List<SupplierProfileResponse> response = supplierProfileService.findAll();
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PutMapping("/me")
    @PreAuthorize("hasRole('SUPPLIER')")
    public ResponseEntity<ApiResponse<SupplierProfileResponse>> update(
            @RequestBody UpdateSupplierProfileRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        SupplierProfileResponse response = supplierProfileService.update(request, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Profile updated successfully"));
    }

    @DeleteMapping("/me")
    @PreAuthorize("hasRole('SUPPLIER')")
    public ResponseEntity<ApiResponse<Void>> delete(
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        supplierProfileService.delete(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(null, "Profile deleted successfully"));
    }
}