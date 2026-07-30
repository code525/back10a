package freight.atexproject.entity;

import freight.atexproject.enums.MessageParentType;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "messages",
        indexes = {
                @Index(name = "idx_messages_thread", columnList = "parent_type, parent_id, supplier_id"),
                @Index(name = "idx_messages_sender", columnList = "sender_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Message extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "parent_type", nullable = false, length = 20)
    private MessageParentType parentType;

    // ID du RFQ ou de l'Inquiry concerné
    @Column(name = "parent_id", nullable = false)
    private UUID parentId;

    // Identifie le fournisseur du fil — indispensable car un RFQ peut
    // être publié vers plusieurs fournisseurs, chacun avec son propre
    // fil de discussion avec le buyer.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_messages_supplier"))
    private User supplier;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sender_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_messages_sender"))
    private User sender;

    @Column(name = "content", columnDefinition = "TEXT")
    private String content;

    @Column(name = "attachment_url", length = 500)
    private String attachmentUrl;

    @Column(name = "attachment_name", length = 255)
    private String attachmentName;

    @Column(name = "read_at")
    private LocalDateTime readAt;
}