/*
package freight.atexproject.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(
        name = "rfq_items",
        indexes = {
                @Index(name = "idx_rfq_items_rfq_id", columnList = "rfq_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RfqItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rfq_id", nullable = false, foreignKey = @ForeignKey(name = "fk_rfq_items_rfq"))
    private Rfq rfq;

    @Column(name = "item_number", nullable = false)
    private Integer itemNumber;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal quantity;

    @Column(name = "unit_of_measure", nullable = false, length = 50)
    private String unitOfMeasure;

    @Column(name = "estimated_unit_price", precision = 19, scale = 2)
    private BigDecimal estimatedUnitPrice;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;
}*/