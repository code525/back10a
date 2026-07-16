package freight.atexproject.dtos;

import freight.atexproject.enums.ProductStatus;
import freight.atexproject.enums.PriceType;
import lombok.Builder;

import java.math.BigDecimal;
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
        PriceType priceType,
        String currency,
        BigDecimal unitPrice,
        BigDecimal maxPrice,
        String supplierCompanyName,
        LocalDateTime createdAt,
        String imageUrl
) {}