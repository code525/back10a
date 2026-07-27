package freight.atexproject.dtos;

import lombok.Builder;

import java.util.List;

@Builder
public record DashboardOverviewResponse(
        long totalRfqs,
        long totalInquiries,
        long totalQuotations,
        long totalProducts,
        long totalBuyers,
        long totalSuppliers,
        long pendingProductValidations,
        long pendingRfqValidations,
        long pendingInquiryValidations,
        List<FinancialVolumeDTO> financialVolumeByCurrency
) {}