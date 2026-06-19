package freight.atexproject.entity;

import freight.atexproject.enums.QuotationStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "quotations",
        indexes = {
                @Index(name = "idx_quotations_inquiry_id",  columnList = "inquiry_id"),
                @Index(name = "idx_quotations_rfq_id",      columnList = "rfq_id"),
                @Index(name = "idx_quotations_supplier_id", columnList = "supplier_id"),
                @Index(name = "idx_quotations_status",      columnList = "status")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Quotation extends BaseEntity {

    @Column(name = "reference_number", nullable = false, unique = true, length = 50)
    private String referenceNumber;

    // Exactly one of inquiry / rfq must be set (enforced in service layer + DB check constraint)

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inquiry_id",
            foreignKey = @ForeignKey(name = "fk_quotations_inquiry"))
    private Inquiry inquiry;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rfq_id",
            foreignKey = @ForeignKey(name = "fk_quotations_rfq"))
    private Rfq rfq;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_quotations_supplier"))
    private User supplier;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private QuotationStatus status = QuotationStatus.DRAFT;

    @Column(name = "price", nullable = false, precision = 19, scale = 2)
    private BigDecimal price;

    @Column(name = "currency", nullable = false, length = 10)
    @Builder.Default
    private String currency = "USD";

    @Column(name = "available_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal availableQuantity;

    @Column(name = "delivery_time_days")
    private Integer deliveryTimeDays;

    @Column(name = "validity_days", nullable = false)
    private Integer validityDays;

    @Column(name = "payment_conditions", length = 500)
    private String paymentConditions;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by_id",
            foreignKey = @ForeignKey(name = "fk_quotations_reviewed_by"))
    private User reviewedBy;

    /**
     * Convenience accessor: returns the buyer-facing reference number
     * of whichever parent (Inquiry or RFQ) this quotation belongs to.
     */
    @Transient
    public String getParentReferenceNumber() {
        if (inquiry != null) return inquiry.getReferenceNumber();
        if (rfq != null)     return rfq.getReferenceNumber();
        return null;
    }
}