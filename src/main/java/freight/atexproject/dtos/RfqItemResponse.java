package freight.atexproject.dtos;

import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Builder
public record RfqItemResponse(
        UUID id,
        Integer itemNumber,
        String description,
        BigDecimal quantity,
        String unitOfMeasure,
        BigDecimal estimatedUnitPrice,
        String notes,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}