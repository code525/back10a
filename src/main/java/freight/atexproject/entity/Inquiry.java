package freight.atexproject.entity;


import freight.atexproject.enums.InquiryStatus;
import freight.atexproject.enums.InquiryType;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "inquiries",
        indexes = {
                @Index(name = "idx_inquiries_rfq_id",      columnList = "rfq_id"),
                @Index(name = "idx_inquiries_supplier_id",  columnList = "supplier_id"),
                @Index(name = "idx_inquiries_status",       columnList = "status")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Inquiry extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rfq_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_inquiries_rfq"))
    private Rfq rfq;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_inquiries_supplier"))
    private User supplier;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private InquiryType type = InquiryType.GENERAL;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private InquiryStatus status = InquiryStatus.OPEN;

    @Column(name = "subject", nullable = false, length = 255)
    private String subject;

    @Column(name = "question", nullable = false, columnDefinition = "TEXT")
    private String question;

    @Column(name = "answer", columnDefinition = "TEXT")
    private String answer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "answered_by_id",
            foreignKey = @ForeignKey(name = "fk_inquiries_answered_by"))
    private User answeredBy;

    @Column(name = "answered_at")
    private LocalDateTime answeredAt;

    @Column(name = "is_public", nullable = false)
    private Boolean isPublic = false;
}