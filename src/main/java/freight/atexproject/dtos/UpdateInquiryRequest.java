package freight.atexproject.dtos;


import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import lombok.Builder;

@Builder
public record UpdateInquiryRequest(

        @Size(min = 5, max = 255, message = "Title must be between 5 and 255 characters")
        String title,

        @Size(max = 5000, message = "Description must not exceed 5000 characters")
        String description,

        @Valid
        QuotationRequestFormDto form
) {}