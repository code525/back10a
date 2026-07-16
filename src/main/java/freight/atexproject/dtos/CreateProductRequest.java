package freight.atexproject.dtos;

import freight.atexproject.enums.PriceType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDate;

@Builder
public record CreateProductRequest(

        @NotBlank(message = "Product name is required")
        @Size(min = 2, max = 255, message = "Name must be between 2 and 255 characters")
        String name,

        @Size(max = 5000, message = "Description must not exceed 5000 characters")
        String description,

        @NotBlank(message = "Category is required")
        @Size(max = 100, message = "Category must not exceed 100 characters")
        String category,

        @Size(max = 100, message = "Sub-category must not exceed 100 characters")
        String subCategory,

        @NotBlank(message = "Unit of measure is required")
        @Size(max = 50, message = "Unit of measure must not exceed 50 characters")
        String unitOfMeasure,

        @Size(max = 100, message = "Origin country must not exceed 100 characters")
        String originCountry,

        @Size(max = 100, message = "Brand must not exceed 100 characters")
        String brand,

        @Size(max = 100, message = "Reference code must not exceed 100 characters")
        String referenceCode,

        @Size(max = 5000, message = "Specifications must not exceed 5000 characters")
        String specifications,

        @NotNull(message = "Price type is required")
        PriceType priceType,

        @NotBlank(message = "Currency is required")
        @Size(max = 10, message = "Currency must not exceed 10 characters")
        String currency,

        @NotNull(message = "Unit price is required")
        @DecimalMin(value = "0.0", inclusive = false, message = "Unit price must be greater than 0")
        BigDecimal unitPrice,

        // Requis uniquement si priceType = RANGE (contrôlé dans le service,
        // pas via une annotation seule car ça dépend d'un autre champ)
        BigDecimal maxPrice,

        LocalDate priceValidUntil
) {}