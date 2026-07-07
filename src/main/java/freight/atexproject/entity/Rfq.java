package freight.atexproject.entity;

import freight.atexproject.enums.RfqPriority;
import freight.atexproject.enums.RfqStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(
        name = "rfqs",
        indexes = {
                @Index(name = "idx_rfqs_buyer_id",          columnList = "buyer_id"),
                @Index(name = "idx_rfqs_status",            columnList = "status"),
                @Index(name = "idx_rfqs_reference_number",  columnList = "reference_number", unique = true)
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Rfq extends BaseEntity {

    @Column(name = "reference_number", nullable = false, unique = true, length = 50)
    private String referenceNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "buyer_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_rfqs_buyer"))
    private User buyer;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    @Builder.Default
    private RfqStatus status = RfqStatus.DRAFT;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 20)
    @Builder.Default
    private RfqPriority priority = RfqPriority.MEDIUM;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    // --- Manually entered product (custom product, not from catalog) ---

    @Column(name = "product_name", nullable = false, length = 255)
    private String productName;

    @Column(name = "product_category", length = 100)
    private String productCategory;

    @Column(name = "product_specifications", columnDefinition = "TEXT")
    private String productSpecifications;

    // --- Shared quotation request form (same fields as Inquiry) ---

    @Embedded
    private QuotationRequestForm form;

    // --- Admin validation ---

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "validated_by_id",
            foreignKey = @ForeignKey(name = "fk_rfqs_validated_by"))
    private User validatedBy;

    @Column(name = "validated_at")
    private LocalDateTime validatedAt;

    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    @Column(name = "admin_notes", columnDefinition = "TEXT")
    private String adminNotes;

    // --- Lifecycle timestamps ---

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @Column(name = "awarded_at")
    private LocalDateTime awardedAt;

    @Column(name = "closed_at")
    private LocalDateTime closedAt;

    @ManyToMany
    @JoinTable(
            name = "rfq_targeted_suppliers",
            joinColumns = @JoinColumn(name = "rfq_id"),
            inverseJoinColumns = @JoinColumn(name = "supplier_id")
    )
    @Builder.Default
    private Set<User> targetedSuppliers = new HashSet<>();
}