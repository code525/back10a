package freight.atexproject.controllers;

import freight.atexproject.dtos.AdminDashboardStatsResponse;
import freight.atexproject.dtos.ApiResponse;
import freight.atexproject.dtos.BuyerDashboardStatsResponse;
import freight.atexproject.dtos.SupplierDashboardStatsResponse;
import freight.atexproject.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<AdminDashboardStatsResponse>> getAdminStats() {
        AdminDashboardStatsResponse response = dashboardService.getAdminStats();
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/buyer")
    @PreAuthorize("hasRole('BUYER')")
    public ResponseEntity<ApiResponse<BuyerDashboardStatsResponse>> getBuyerStats(
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        BuyerDashboardStatsResponse response = dashboardService.getBuyerStats(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/supplier")
    @PreAuthorize("hasRole('SUPPLIER')")
    public ResponseEntity<ApiResponse<SupplierDashboardStatsResponse>> getSupplierStats(
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        SupplierDashboardStatsResponse response = dashboardService.getSupplierStats(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}