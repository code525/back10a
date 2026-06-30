package freight.atexproject.dtos;

import java.util.List;
import java.util.UUID;

public record SupplierProfileResponse(
        UUID id,
        UUID supplierId,
        String supplierEmail,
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