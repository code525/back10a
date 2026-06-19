package freight.atexproject.dtos;


import freight.atexproject.enums.RfqPriority;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Builder;

@Builder
public record UpdateRfqRequest(

        @Size(min = 5, max = 255, message = "Title must be between 5 and 255 characters")
        String title,

        @Size(max = 5000, message = "Description must not exceed 5000 characters")
        String description,

        RfqPriority priority,

        // Manually entered product
        @Size(max = 255, message = "Product name must not exceed 255 characters")
        String productName,

        @Size(max = 100, message = "Product category must not exceed 100 characters")
        String productCategory,

        @Size(max = 5000, message = "Product specifications must not exceed 5000 characters")
        String productSpecifications,

        @Valid
        QuotationRequestFormDto form

) {
}