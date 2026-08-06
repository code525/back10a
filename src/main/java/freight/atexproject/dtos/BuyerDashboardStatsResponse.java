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
public class BuyerDashboardStatsResponse {

    private List<StatusCount> myRfqsByStatus;
    private List<StatusCount> myInquiriesByStatus;
    private long totalQuotationsReceived;
    private long unreadNotifications;





}