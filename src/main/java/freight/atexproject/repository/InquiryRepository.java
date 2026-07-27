package freight.atexproject.repository;


import freight.atexproject.dtos.StatusCount;
import freight.atexproject.entity.Inquiry;
import freight.atexproject.enums.InquiryStatus;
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
public interface InquiryRepository extends JpaRepository<Inquiry, UUID> {

    boolean existsByReferenceNumber(String referenceNumber);

    Optional<Inquiry> findByReferenceNumber(String referenceNumber);

    @Query("""
        SELECT i FROM Inquiry i
        WHERE i.buyer.id = :buyerId
        AND (:status IS NULL OR i.status = :status)
        AND (:search IS NULL
             OR LOWER(i.title)           LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
             OR LOWER(i.referenceNumber) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%')))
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
               OR LOWER(i.title)           LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
               OR LOWER(i.referenceNumber) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%')))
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


    @Query("SELECT new freight.atexproject.dtos.StatusCount(CAST(i.status AS string), COUNT(i)) " +
            "FROM Inquiry i GROUP BY i.status")
    List<StatusCount> countGroupByStatus();

    @Query("SELECT new freight.atexproject.dtos.StatusCount(CAST(i.status AS string), COUNT(i)) " +
            "FROM Inquiry i WHERE i.buyer.id = :buyerId GROUP BY i.status")
    List<StatusCount> countGroupByStatusForBuyer(@Param("buyerId") UUID buyerId);



    @Query(value = """
    SELECT to_char(date_trunc('month', i.created_at), 'YYYY-MM') AS month, COUNT(*) AS cnt
    FROM inquiries i
    WHERE i.status != 'DRAFT'
    GROUP BY 1 ORDER BY 1
    """, nativeQuery = true)
    List<Object[]> countInquiriesByMonthRaw();

    @Query(value = """
    SELECT p.category, COUNT(*) AS cnt
    FROM inquiries i
    JOIN products p ON p.id = i.product_id
    WHERE i.status != 'DRAFT'
    GROUP BY p.category ORDER BY cnt DESC LIMIT 10
    """, nativeQuery = true)
    List<Object[]> countInquiriesByCategoryRaw();

    @Query(value = """
    SELECT destination_country, COUNT(*) AS cnt
    FROM inquiries
    WHERE status != 'DRAFT' AND destination_country IS NOT NULL
    GROUP BY destination_country ORDER BY cnt DESC LIMIT 10
    """, nativeQuery = true)
    List<Object[]> countInquiriesByCountryRaw();


    long countByStatus(InquiryStatus status);
}