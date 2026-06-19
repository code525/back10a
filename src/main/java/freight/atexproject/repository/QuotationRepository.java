package freight.atexproject.repository;

import freight.atexproject.entity.Quotation;
import freight.atexproject.enums.QuotationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface QuotationRepository extends JpaRepository<Quotation, UUID> {

    boolean existsByReferenceNumber(String referenceNumber);

    boolean existsByInquiryIdAndSupplierId(UUID inquiryId, UUID supplierId);

    boolean existsByRfqIdAndSupplierId(UUID rfqId, UUID supplierId);

    Optional<Quotation> findByReferenceNumber(String referenceNumber);

    @Query("""
            SELECT q FROM Quotation q
            WHERE q.inquiry.id = :inquiryId
            AND (:status IS NULL OR q.status = :status)
            """)
    Page<Quotation> findByInquiryWithFilters(
            @Param("inquiryId") UUID inquiryId,
            @Param("status")    QuotationStatus status,
            Pageable pageable
    );

    @Query("""
            SELECT q FROM Quotation q
            WHERE q.rfq.id = :rfqId
            AND (:status IS NULL OR q.status = :status)
            """)
    Page<Quotation> findByRfqWithFilters(
            @Param("rfqId")  UUID rfqId,
            @Param("status") QuotationStatus status,
            Pageable pageable
    );

    @Query("""
            SELECT q FROM Quotation q
            WHERE q.supplier.id = :supplierId
            AND (:status IS NULL OR q.status = :status)
            """)
    Page<Quotation> findBySupplierWithFilters(
            @Param("supplierId") UUID supplierId,
            @Param("status")     QuotationStatus status,
            Pageable pageable
    );

    @Query("""
            SELECT q FROM Quotation q
            WHERE (:status     IS NULL OR q.status        = :status)
            AND   (:inquiryId  IS NULL OR q.inquiry.id     = :inquiryId)
            AND   (:rfqId      IS NULL OR q.rfq.id         = :rfqId)
            AND   (:supplierId IS NULL OR q.supplier.id    = :supplierId)
            """)
    Page<Quotation> findAllWithFilters(
            @Param("status")     QuotationStatus status,
            @Param("inquiryId")  UUID inquiryId,
            @Param("rfqId")      UUID rfqId,
            @Param("supplierId") UUID supplierId,
            Pageable pageable
    );

    long countByInquiryIdAndStatus(UUID inquiryId, QuotationStatus status);

    long countByRfqIdAndStatus(UUID rfqId, QuotationStatus status);
}