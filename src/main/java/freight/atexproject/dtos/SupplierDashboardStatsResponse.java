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
public class SupplierDashboardStatsResponse {

    private List<StatusCount> myProductsByStatus;
    private List<StatusCount> myQuotationsByStatus;
    private long publishedRfqsAvailable;
    private long inquiriesForwardedToMe;
    private long unreadNotifications;
}