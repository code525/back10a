package freight.atexproject.repository;

import freight.atexproject.dtos.StatusCount;
import freight.atexproject.entity.Quotation;
import freight.atexproject.enums.QuotationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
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


    @Query("SELECT new freight.atexproject.dtos.StatusCount(CAST(q.status AS string), COUNT(q)) " +
            "FROM Quotation q GROUP BY q.status")
    List<StatusCount> countGroupByStatus();

    @Query("SELECT new freight.atexproject.dtos.StatusCount(CAST(q.status AS string), COUNT(q)) " +
            "FROM Quotation q WHERE q.supplier.id = :supplierId GROUP BY q.status")
    List<StatusCount> countGroupByStatusForSupplier(@Param("supplierId") UUID supplierId);

    // Une Quotation référence SOIT une Inquiry SOIT un Rfq (jamais les deux, voir
// QuotationServiceImpl.create : hasInquiry == hasRfq -> exception).
// On doit donc compter des deux côtés pour retrouver "les devis reçus par ce buyer".
//
// Important : on exclut aussi le statut DRAFT, comme le fait déjà
// QuotationServiceImpl.resolveStatusForBuyer() ("Buyers must never see DRAFT quotations").
// Sans ce filtre, un buyer verrait dans ses stats des devis qu'il n'a
// pas le droit de voir ailleurs dans l'app.
    @Query("SELECT COUNT(q) FROM Quotation q " +
            "WHERE ((q.inquiry IS NOT NULL AND q.inquiry.buyer.id = :buyerId) " +
            "    OR (q.rfq IS NOT NULL AND q.rfq.buyer.id = :buyerId)) " +
            "AND q.status <> freight.atexproject.enums.QuotationStatus.DRAFT")
    long countReceivedForBuyer(@Param("buyerId") UUID buyerId);
}