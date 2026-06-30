package freight.atexproject.dtos;


import java.util.List;

public record UpdateSupplierProfileRequest(
        String companyName,
        String description,
        List<String> categories,
        List<String> countriesServed,
        List<String> incotermSupported,
        List<String> certifications,
        Double minQuantity,
        Double maxQuantity,
        String unitOfMeasure,
        Integer experienceYears
) {}