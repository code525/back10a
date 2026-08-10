package freight.atexproject.dtos;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class RecentQuotationDTO {
    private String id;
    private String rfqTitle;
    private String supplierName;
    private BigDecimal amount;
    private String currency;
    private String status;
    private LocalDateTime receivedAt;
}