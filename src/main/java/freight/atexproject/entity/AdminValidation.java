package freight.atexproject.entity;

import freight.atexproject.enums.ValidationType;
import freight.atexproject.enums.ValidationStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "admin_validations",
        indexes = {
                @Index(name = "idx_admin_validations_validator_id",   columnList = "validator_id"),
                @Index(name = "idx_admin_validations_requester_id",   columnList = "requester_id"),
                @Index(name = "idx_admin_validations_status",         columnList = "status"),
                @Index(name = "idx_admin_validations_type",           columnList = "type"),
                @Index(name = "idx_admin_validations_target_id",      columnList = "target_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminValidation extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 30)
    private ValidationType type;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    @Builder.Default
    private ValidationStatus status = ValidationStatus.PENDING;

    /**
     * Generic reference to the validated entity (RFQ id, Quotation id, User id, etc.)
     */
    @Column(name = "target_id", nullable = false)
    private UUID targetId;

    /**
     * Human-readable label for the target (e.g. RFQ reference number, supplier email).
     */
    @Column(name = "target_reference", nullable = false, length = 255)
    private String targetReference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requester_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_admin_validations_requester"))
    private User requester;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "validator_id",
            foreignKey = @ForeignKey(name = "fk_admin_validations_validator"))
    private User validator;

    @Column(name = "subject", nullable = false, length = 255)
    private String subject;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "admin_notes", columnDefinition = "TEXT")
    private String adminNotes;

    @Column(name = "revision_instructions", columnDefinition = "TEXT")
    private String revisionInstructions;

    @Column(name = "validated_at")
    private LocalDateTime validatedAt;

    @Column(name = "due_date")
    private LocalDateTime dueDate;
}