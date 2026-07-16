package freight.atexproject.entity;

import freight.atexproject.enums.ProductStatus;
import freight.atexproject.enums.PriceType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "products",
        indexes = {
                @Index(name = "idx_products_supplier_id", columnList = "supplier_id"),
                @Index(name = "idx_products_status",      columnList = "status"),
                @Index(name = "idx_products_category",    columnList = "category")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Product extends BaseEntity {

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "category", nullable = false, length = 100)
    private String category;

    @Column(name = "sub_category", length = 100)
    private String subCategory;

    @Column(name = "unit_of_measure", nullable = false, length = 50)
    private String unitOfMeasure;

    @Column(name = "origin_country", length = 100)
    private String originCountry;

    @Column(name = "brand", length = 100)
    private String brand;

    @Column(name = "reference_code", length = 100)
    private String referenceCode;

    @Column(name = "specifications", columnDefinition = "TEXT")
    private String specifications;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ProductStatus status = ProductStatus.PENDING_VALIDATION;

    // --- Pricing Information ---

    @Enumerated(EnumType.STRING)
    @Column(name = "price_type", length = 20)
    private PriceType priceType;

    @Column(name = "currency", length = 10)
    private String currency;

    @Column(name = "unit_price", precision = 14, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "max_price", precision = 14, scale = 2)
    private BigDecimal maxPrice;

    @Column(name = "price_valid_until")
    private LocalDate priceValidUntil;

    // --- fin Pricing Information ---

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_products_supplier"))
    private User supplier;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "validated_by_id",
            foreignKey = @ForeignKey(name = "fk_products_validated_by"))
    private User validatedBy;

    @Column(name = "validated_at")
    private LocalDateTime validatedAt;

    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    @Column(name = "image_url")
    private String imageUrl;
}