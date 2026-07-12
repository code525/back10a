package freight.atexproject.dtos;

import freight.atexproject.enums.ProductStatus;
import lombok.Builder;

import java.time.LocalDateTime;
import java.util.UUID;

@Builder
public record ProductSummaryResponse(
        UUID id,
        String name,
        String category,
        String subCategory,
        String unitOfMeasure,
        String originCountry,
        String brand,
        String referenceCode,
        ProductStatus status,
        String supplierCompanyName,
        LocalDateTime createdAt,
        String imageUrl
) {}
