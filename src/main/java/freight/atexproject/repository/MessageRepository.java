package freight.atexproject.repository;

import freight.atexproject.entity.Message;
import freight.atexproject.enums.MessageParentType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface MessageRepository extends JpaRepository<Message, UUID> {

    List<Message> findByParentTypeAndParentIdAndSupplierIdOrderByCreatedAtAsc(
            MessageParentType parentType, UUID parentId, UUID supplierId
    );

    // Tous les fils où l'utilisateur est soit le buyer propriétaire du RFQ/Inquiry, soit le supplier ciblé.
    // On récupère d'abord les fils où il est SUPPLIER directement.
    @Query("""
        SELECT DISTINCT m.parentType, m.parentId, m.supplier.id
        FROM Message m
        WHERE m.supplier.id = :userId
        """)
    List<Object[]> findThreadKeysAsSupplier(@Param("userId") UUID userId);

    @Query("""
        SELECT DISTINCT m.parentType, m.parentId, m.supplier.id
        FROM Message m
        WHERE m.parentType = freight.atexproject.enums.MessageParentType.RFQ
          AND m.parentId IN (SELECT r.id FROM Rfq r WHERE r.buyer.id = :userId)
        """)
    List<Object[]> findRfqThreadKeysAsBuyer(@Param("userId") UUID userId);

    @Query("""
        SELECT DISTINCT m.parentType, m.parentId, m.supplier.id
        FROM Message m
        WHERE m.parentType = freight.atexproject.enums.MessageParentType.INQUIRY
          AND m.parentId IN (SELECT i.id FROM Inquiry i WHERE i.buyer.id = :userId)
        """)
    List<Object[]> findInquiryThreadKeysAsBuyer(@Param("userId") UUID userId);

    long countByParentTypeAndParentIdAndSupplierIdAndSenderIdNotAndReadAtIsNull(
            MessageParentType parentType, UUID parentId, UUID supplierId, UUID excludedSenderId
    );

    @Query("""
        SELECT m FROM Message m
        WHERE m.parentType = :parentType AND m.parentId = :parentId AND m.supplier.id = :supplierId
        ORDER BY m.createdAt DESC LIMIT 1
        """)
    Message findLastMessage(
            @Param("parentType") MessageParentType parentType,
            @Param("parentId") UUID parentId,
            @Param("supplierId") UUID supplierId
    );

    @Query("""
        SELECT m FROM Message m
        WHERE (m.sender.id = :userId OR m.supplier.id = :userId)
          AND LOWER(m.content) LIKE LOWER(CONCAT('%', :search, '%'))
        ORDER BY m.createdAt DESC
        """)
    List<Message> searchMyMessages(@Param("userId") UUID userId, @Param("search") String search);
}