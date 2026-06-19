package freight.atexproject.entity;


import freight.atexproject.enums.InquiryStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "inquiries",
        indexes = {
                @Index(name = "idx_inquiries_buyer_id",   columnList = "buyer_id"),
                @Index(name = "idx_inquiries_product_id", columnList = "product_id"),
                @Index(name = "idx_inquiries_status",     columnList = "status")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Inquiry extends BaseEntity {

    @Column(name = "reference_number", nullable = false, unique = true, length = 50)
    private String referenceNumber;

    // Buyer who created this inquiry
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "buyer_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_inquiries_buyer"))
    private User buyer;

    // Product selected from approved catalog
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_inquiries_product"))
    private Product product;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    @Builder.Default
    private InquiryStatus status = InquiryStatus.DRAFT;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    // Shared quotation request form (same fields as RFQ)
    @Embedded
    private QuotationRequestForm form;

    // Admin validation fields
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "validated_by_id",
            foreignKey = @ForeignKey(name = "fk_inquiries_validated_by"))
    private User validatedBy;

    @Column(name = "validated_at")
    private LocalDateTime validatedAt;

    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    @Column(name = "admin_notes", columnDefinition = "TEXT")
    private String adminNotes;

    // Forwarding / closing timestamps
    @Column(name = "forwarded_at")
    private LocalDateTime forwardedAt;

    @Column(name = "awarded_at")
    private LocalDateTime awardedAt;

    @Column(name = "closed_at")
    private LocalDateTime closedAt;
}