package freight.atexproject.dtos;

import freight.atexproject.enums.NegotiationRole;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Builder
public record NegotiationResponse(
        UUID id,
        NegotiationRole proposedByRole,
        String proposedByName,
        BigDecimal price,
        String currency,
        BigDecimal availableQuantity,
        Integer deliveryTimeDays,
        Integer validityDays,
        String paymentConditions,
        String message,
        LocalDateTime createdAt
) {}