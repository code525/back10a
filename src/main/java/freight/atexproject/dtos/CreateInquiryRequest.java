package freight.atexproject.dtos;

import freight.atexproject.enums.InquiryType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Builder;

import java.util.UUID;

@Builder
public record CreateInquiryRequest(

        @NotNull(message = "Product ID is required")
        UUID productId,

        @NotBlank(message = "Title is required")
        @Size(min = 5, max = 255, message = "Title must be between 5 and 255 characters")
        String title,

        @Size(max = 5000, message = "Description must not exceed 5000 characters")
        String description,

        @NotNull(message = "Quotation request form is required")
        @Valid
        QuotationRequestFormDto form
) {}