package freight.atexproject.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record CreateSupplierProfileRequest(

        @NotBlank(message = "Company name is required")
        String companyName,
        String description,
        @NotEmpty(message = "At least one category is required")
        List<String> categories,
        @NotEmpty(message = "At least one served country is required")
        List<String> countriesServed,
        List<String> incotermSupported,
        List<String> certifications,
        Double minQuantity,
        Double maxQuantity,
        String unitOfMeasure,
        Integer experienceYears
) {}