package freight.atexproject.dtos;

import jakarta.validation.constraints.*;
import lombok.Builder;

import java.math.BigDecimal;
import java.util.UUID;

@Builder
public record CreateQuotationRequest(

        // Exactly one of inquiryId / rfqId must be provided (validated in service layer)
        UUID inquiryId,

        UUID rfqId,

        @NotNull(message = "Price is required")
        @DecimalMin(value = "0.01", message = "Price must be greater than 0")
        @Digits(integer = 17, fraction = 2, message = "Price format is invalid")
        BigDecimal price,

        @Size(max = 10, message = "Currency code must not exceed 10 characters")
        String currency,

        @NotNull(message = "Available quantity is required")
        @DecimalMin(value = "0.0001", message = "Available quantity must be greater than 0")
        @Digits(integer = 15, fraction = 4, message = "Quantity format is invalid")
        BigDecimal availableQuantity,

        @Min(value = 1,    message = "Delivery time must be at least 1 day")
        @Max(value = 3650, message = "Delivery time cannot exceed 3650 days")
        Integer deliveryTimeDays,

        @NotNull(message = "Validity days is required")
        @Min(value = 1,   message = "Validity must be at least 1 day")
        @Max(value = 365, message = "Validity cannot exceed 365 days")
        Integer validityDays,

        @Size(max = 500, message = "Payment conditions must not exceed 500 characters")
        String paymentConditions,

        @Size(max = 5000, message = "Notes must not exceed 5000 characters")
        String notes
) {}