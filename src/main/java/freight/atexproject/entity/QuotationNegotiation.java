package freight.atexproject.entity;

import freight.atexproject.enums.NegotiationRole;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "quotation_negotiations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuotationNegotiation extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quotation_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_negotiation_quotation"))
    private Quotation quotation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proposed_by_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_negotiation_proposed_by"))
    private User proposedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "proposed_by_role", nullable = false, length = 20)
    private NegotiationRole proposedByRole;

    @Column(name = "price", nullable = false, precision = 19, scale = 2)
    private BigDecimal price;

    @Column(name = "currency", nullable = false, length = 10)
    private String currency;

    @Column(name = "available_quantity", precision = 19, scale = 4)
    private BigDecimal availableQuantity;

    @Column(name = "delivery_time_days")
    private Integer deliveryTimeDays;

    @Column(name = "validity_days")
    private Integer validityDays;

    @Column(name = "payment_conditions", length = 500)
    private String paymentConditions;

    @Column(name = "message", length = 2000)
    private String message;
}