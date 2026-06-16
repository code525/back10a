package freight.atexproject.dtos;



import jakarta.validation.constraints.*;
import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record RfqItemRequest(

        @NotBlank(message = "Item description is required")
        @Size(max = 2000, message = "Description must not exceed 2000 characters")
        String description,

        @NotNull(message = "Quantity is required")
        @DecimalMin(value = "0.0001", message = "Quantity must be greater than 0")
        @Digits(integer = 15, fraction = 4, message = "Quantity format is invalid")
        BigDecimal quantity,

        @NotBlank(message = "Unit of measure is required")
        @Size(max = 50, message = "Unit of measure must not exceed 50 characters")
        String unitOfMeasure,

        @DecimalMin(value = "0.00", message = "Estimated unit price must be non-negative")
        @Digits(integer = 17, fraction = 2, message = "Price format is invalid")
        BigDecimal estimatedUnitPrice,

        @Size(max = 2000, message = "Notes must not exceed 2000 characters")
        String notes
) {}