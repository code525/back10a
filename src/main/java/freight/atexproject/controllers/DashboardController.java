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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import freight.atexproject.dtos.*;

import java.util.List;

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


    @GetMapping("/overview")
    public ResponseEntity<ApiResponse<DashboardOverviewResponse>> getOverview() {
        return ResponseEntity.ok(ApiResponse.success(dashboardService.getOverview()));
    }

    @GetMapping("/requests-per-month")
    public ResponseEntity<ApiResponse<List<MonthCountDTO>>> getRequestsPerMonth() {
        return ResponseEntity.ok(ApiResponse.success(dashboardService.getRequestsPerMonth()));
    }

    @GetMapping("/acceptance-rate")
    public ResponseEntity<ApiResponse<AcceptanceRateDTO>> getAcceptanceRate() {
        return ResponseEntity.ok(ApiResponse.success(dashboardService.getAcceptanceRate()));
    }

    @GetMapping("/avg-response-time")
    public ResponseEntity<ApiResponse<AvgResponseTimeDTO>> getAvgResponseTime() {
        return ResponseEntity.ok(ApiResponse.success(dashboardService.getAvgResponseTime()));
    }

    @GetMapping("/top-suppliers")
    public ResponseEntity<ApiResponse<List<SupplierPerformanceDTO>>> getTopSuppliers(
            @RequestParam(defaultValue = "10") int limit
    ) {
        return ResponseEntity.ok(ApiResponse.success(dashboardService.getTopSuppliers(limit)));
    }

    @GetMapping("/top-categories")
    public ResponseEntity<ApiResponse<List<CategoryCountDTO>>> getTopCategories() {
        return ResponseEntity.ok(ApiResponse.success(dashboardService.getTopCategories()));
    }

    @GetMapping("/top-countries")
    public ResponseEntity<ApiResponse<List<CountryCountDTO>>> getTopCountries() {
        return ResponseEntity.ok(ApiResponse.success(dashboardService.getTopCountries()));
    }

    @GetMapping("/negotiation-trends")
    public ResponseEntity<ApiResponse<List<NegotiationTrendDTO>>> getNegotiationTrends() {
        return ResponseEntity.ok(ApiResponse.success(dashboardService.getNegotiationTrends()));
    }

    @GetMapping("/financial-volume")
    public ResponseEntity<ApiResponse<List<FinancialVolumeDTO>>> getFinancialVolume() {
        return ResponseEntity.ok(ApiResponse.success(dashboardService.getFinancialVolume()));
    }
}
