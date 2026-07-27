package freight.atexproject.service;

import freight.atexproject.dtos.AdminDashboardStatsResponse;
import freight.atexproject.dtos.BuyerDashboardStatsResponse;
import freight.atexproject.dtos.FinancialVolumeDTO;
import freight.atexproject.dtos.SupplierDashboardStatsResponse;
import freight.atexproject.dtos.*;

import java.util.List;

public interface DashboardService {

    AdminDashboardStatsResponse getAdminStats();

    BuyerDashboardStatsResponse getBuyerStats(String buyerEmail);

    SupplierDashboardStatsResponse getSupplierStats(String supplierEmail);


    DashboardOverviewResponse getOverview();
    List<MonthCountDTO> getRequestsPerMonth();
    AcceptanceRateDTO getAcceptanceRate();
    AvgResponseTimeDTO getAvgResponseTime();
    List<SupplierPerformanceDTO> getTopSuppliers(int limit);
    List<CategoryCountDTO> getTopCategories();
    List<CountryCountDTO> getTopCountries();
    List<NegotiationTrendDTO> getNegotiationTrends();
    List<FinancialVolumeDTO> getFinancialVolume();
    public interface AvgResponseTimeProjection { Double getAvgDays();
        Long getSampleSize();
    }
}