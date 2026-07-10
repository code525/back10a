package freight.atexproject.service;

import freight.atexproject.dtos.AdminDashboardStatsResponse;
import freight.atexproject.dtos.BuyerDashboardStatsResponse;
import freight.atexproject.dtos.SupplierDashboardStatsResponse;

public interface DashboardService {

    AdminDashboardStatsResponse getAdminStats();

    BuyerDashboardStatsResponse getBuyerStats(String buyerEmail);

    SupplierDashboardStatsResponse getSupplierStats(String supplierEmail);
}