package freight.atexproject.dtos;

import freight.atexproject.enums.ProductStatus;
import freight.atexproject.enums.PriceType;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Builder
public record ProductResponse(
        UUID id,
        String name,
        String description,
        String category,
        String subCategory,
        String unitOfMeasure,
        String originCountry,
        String brand,
        String referenceCode,
        String specifications,
        ProductStatus status,
        PriceType priceType,
        String currency,
        BigDecimal unitPrice,
        BigDecimal maxPrice,
        LocalDate priceValidUntil,
        SupplierSummary supplier,
        ValidatedBySummary validatedBy,
        LocalDateTime validatedAt,
        String rejectionReason,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        String imageUrl
) {
    @Builder
    public record SupplierSummary(UUID id, String firstName, String lastName,
                                  String email, String companyName) {}

    @Builder
    public record ValidatedBySummary(UUID id, String firstName, String lastName, String email) {}
}