package freight.atexproject.entity;

import freight.atexproject.enums.RfqPriority;
import freight.atexproject.enums.RfqStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "rfqs",
        indexes = {
                @Index(name = "idx_rfqs_buyer_id", columnList = "buyer_id"),
                @Index(name = "idx_rfqs_status", columnList = "status"),
                @Index(name = "idx_rfqs_reference_number", columnList = "reference_number", unique = true)
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor

public class Rfq extends BaseEntity {

    @Column(name = "reference_number", nullable = false, unique = true, length = 50)
    private String referenceNumber;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private RfqStatus status = RfqStatus.DRAFT;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 20)
    private RfqPriority priority = RfqPriority.MEDIUM;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "buyer_id", nullable = false, foreignKey = @ForeignKey(name = "fk_rfqs_buyer"))
    private User buyer;

    @Column(name = "submission_deadline", nullable = false)
    private LocalDateTime submissionDeadline;

    @Column(name = "budget", precision = 19, scale = 2)
    private BigDecimal budget;

    @Column(name = "currency", length = 10)
    private String currency = "USD";

    @Column(name = "delivery_location", length = 255)
    private String deliveryLocation;

    @Column(name = "terms_and_conditions", columnDefinition = "TEXT")
    private String termsAndConditions;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @Column(name = "closed_at")
    private LocalDateTime closedAt;

    @OneToMany(
            mappedBy = "rfq",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    private List<RfqItem> items = new ArrayList<>();

    public void addItem(RfqItem item) {
        items.add(item);
        item.setRfq(this);
    }

    public void removeItem(RfqItem item) {
        items.remove(item);
        item.setRfq(null);
    }
}