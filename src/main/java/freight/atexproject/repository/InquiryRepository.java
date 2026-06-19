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

import java.util.Optional;
import java.util.UUID;

@Repository
public interface InquiryRepository extends JpaRepository<Inquiry, UUID> {

    boolean existsByReferenceNumber(String referenceNumber);

    Optional<Inquiry> findByReferenceNumber(String referenceNumber);

    @Query("""
            SELECT i FROM Inquiry i
            WHERE i.buyer.id = :buyerId
            AND (:status IS NULL OR i.status = :status)
            AND (:search IS NULL
                 OR LOWER(i.title)           LIKE LOWER(CONCAT('%', :search, '%'))
                 OR LOWER(i.referenceNumber) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Inquiry> findByBuyerWithFilters(
            @Param("buyerId") UUID buyerId,
            @Param("status")  InquiryStatus status,
            @Param("search")  String search,
            Pageable pageable
    );

    @Query("""
            SELECT i FROM Inquiry i
            WHERE (:status    IS NULL OR i.status       = :status)
            AND   (:buyerId   IS NULL OR i.buyer.id     = :buyerId)
            AND   (:productId IS NULL OR i.product.id   = :productId)
            AND   (:search    IS NULL
                   OR LOWER(i.title)           LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(i.referenceNumber) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Inquiry> findAllWithFilters(
            @Param("status")    InquiryStatus status,
            @Param("buyerId")   UUID buyerId,
            @Param("productId") UUID productId,
            @Param("search")    String search,
            Pageable pageable
    );

    // Used by supplier matching: find inquiries forwarded to a supplier
    // via their products
    @Query("""
            SELECT i FROM Inquiry i
            WHERE i.product.supplier.id = :supplierId
            AND i.status = 'FORWARDED_TO_SUPPLIERS'
            """)
    Page<Inquiry> findForwardedToSupplier(
            @Param("supplierId") UUID supplierId,
            Pageable pageable
    );
}