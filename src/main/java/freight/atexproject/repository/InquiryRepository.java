package freight.atexproject.repository;


import freight.atexproject.entity.Inquiry;
import freight.atexproject.enums.InquiryStatus;
import freight.atexproject.enums.InquiryType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface InquiryRepository extends JpaRepository<Inquiry, UUID> {

    @Query("""
            SELECT i FROM Inquiry i
            WHERE i.rfq.id = :rfqId
            AND (:status IS NULL OR i.status = :status)
            AND (:type   IS NULL OR i.type   = :type)
            """)
    Page<Inquiry> findByRfqWithFilters(
            @Param("rfqId")  UUID rfqId,
            @Param("status") InquiryStatus status,
            @Param("type")   InquiryType type,
            Pageable pageable
    );

    @Query("""
            SELECT i FROM Inquiry i
            WHERE i.rfq.id = :rfqId
            AND (i.isPublic = true OR i.supplier.id = :requesterId)
            AND (:status IS NULL OR i.status = :status)
            AND (:type   IS NULL OR i.type   = :type)
            """)
    Page<Inquiry> findByRfqVisibleToSupplier(
            @Param("rfqId")       UUID rfqId,
            @Param("requesterId") UUID requesterId,
            @Param("status")      InquiryStatus status,
            @Param("type")        InquiryType type,
            Pageable pageable
    );

    @Query("""
            SELECT i FROM Inquiry i
            WHERE i.supplier.id = :supplierId
            AND (:status IS NULL OR i.status = :status)
            AND (:type   IS NULL OR i.type   = :type)
            """)
    Page<Inquiry> findBySupplierWithFilters(
            @Param("supplierId") UUID supplierId,
            @Param("status")     InquiryStatus status,
            @Param("type")       InquiryType type,
            Pageable pageable
    );

    long countByRfqIdAndStatus(UUID rfqId, InquiryStatus status);

    boolean existsByRfqIdAndSupplierIdAndSubject(UUID rfqId, UUID supplierId, String subject);
}