package freight.atexproject.dtos;


import freight.atexproject.enums.RfqPriority;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Builder
public record CreateRfqRequest(

        @NotBlank(message = "Title is required")
        @Size(min = 5, max = 255, message = "Title must be between 5 and 255 characters")
        String title,

        @Size(max = 5000, message = "Description must not exceed 5000 characters")
        String description,

        @NotNull(message = "Priority is required")
        RfqPriority priority,

        @NotNull(message = "Submission deadline is required")
        @Future(message = "Submission deadline must be in the future")
        LocalDateTime submissionDeadline,

        @DecimalMin(value = "0.00", message = "Budget must be non-negative")
        @Digits(integer = 17, fraction = 2, message = "Budget format is invalid")
        BigDecimal budget,

        @Size(max = 10, message = "Currency code must not exceed 10 characters")
        String currency,

        @Size(max = 255, message = "Delivery location must not exceed 255 characters")
        String deliveryLocation,

        @Size(max = 10000, message = "Terms and conditions must not exceed 10000 characters")
        String termsAndConditions,

        @NotEmpty(message = "At least one item is required")
        @Size(max = 500, message = "Cannot exceed 500 items per RFQ")
        @Valid
        List<RfqItemRequest> items
) {}