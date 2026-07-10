package freight.atexproject.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminDashboardStatsResponse {

    private long totalProducts;
    private long totalRfqs;
    private long totalInquiries;
    private long totalQuotations;
    private long totalUsers;

    private List<StatusCount> productsByStatus;
    private List<StatusCount> rfqsByStatus;
    private List<StatusCount> inquiriesByStatus;
    private List<StatusCount> quotationsByStatus;
}