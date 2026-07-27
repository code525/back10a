package freight.atexproject.repository;

import freight.atexproject.dtos.StatusCount;
import freight.atexproject.entity.Rfq;
import freight.atexproject.enums.RfqPriority;
import freight.atexproject.enums.RfqStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RfqRepository extends JpaRepository<Rfq, UUID>, JpaSpecificationExecutor<Rfq> {

    boolean existsByReferenceNumber(String referenceNumber);

    Optional<Rfq> findByReferenceNumber(String referenceNumber);


    @Query("""
        SELECT r FROM Rfq r
        WHERE r.buyer.id = :buyerId
        AND (:status   IS NULL OR r.status   = :status)
        AND (:priority IS NULL OR r.priority = :priority)
        AND (CAST(:search AS string) IS NULL
             OR LOWER(r.title)           LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
             OR LOWER(r.referenceNumber) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
             OR LOWER(r.productName)     LIKE LOWER(CONCAT('%', CAST(:search AS string), '%')))
        """)
    Page<Rfq> findByBuyerWithFilters(
            @Param("buyerId")  UUID buyerId,
            @Param("status")   RfqStatus status,
            @Param("priority") RfqPriority priority,
            @Param("search")   String search,
            Pageable pageable
    );

    @Query("""
        SELECT r FROM Rfq r
        WHERE (:status              IS NULL OR r.status   = :status)
        AND   (:priority            IS NULL OR r.priority = :priority)
        AND   (CAST(:buyerId AS uuid) IS NULL OR r.buyer.id = CAST(:buyerId AS uuid))
        AND   (CAST(:search AS string) IS NULL
               OR LOWER(r.title)           LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
               OR LOWER(r.referenceNumber) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
               OR LOWER(r.productName)     LIKE LOWER(CONCAT('%', CAST(:search AS string), '%')))
        """)
    Page<Rfq> findAllWithFilters(
            @Param("status")   RfqStatus status,
            @Param("priority") RfqPriority priority,
            @Param("buyerId")  UUID buyerId,
            @Param("search")   String search,
            Pageable pageable
    );

    long countByBuyerIdAndStatus(UUID buyerId, RfqStatus status);

    @Query("SELECT new freight.atexproject.dtos.StatusCount(CAST(r.status AS string), COUNT(r)) " +
            "FROM Rfq r GROUP BY r.status")
    List<StatusCount> countGroupByStatus();

    @Query("SELECT new freight.atexproject.dtos.StatusCount(CAST(r.status AS string), COUNT(r)) " +
            "FROM Rfq r WHERE r.buyer.id = :buyerId GROUP BY r.status")
    List<StatusCount> countGroupByStatusForBuyer(@Param("buyerId") UUID buyerId);



    @Query(value = """
    SELECT to_char(date_trunc('month', created_at), 'YYYY-MM') AS month, COUNT(*) AS cnt
    FROM rfqs
    WHERE status != 'DRAFT'
    GROUP BY 1 ORDER BY 1
    """, nativeQuery = true)
    List<Object[]> countRfqsByMonthRaw();

    @Query(value = """
    SELECT product_category, COUNT(*) AS cnt
    FROM rfqs
    WHERE status != 'DRAFT' AND product_category IS NOT NULL
    GROUP BY product_category ORDER BY cnt DESC LIMIT 10
    """, nativeQuery = true)
    List<Object[]> countRfqsByCategoryRaw();

    @Query(value = """
    SELECT destination_country, COUNT(*) AS cnt
    FROM rfqs
    WHERE status != 'DRAFT' AND destination_country IS NOT NULL
    GROUP BY destination_country ORDER BY cnt DESC LIMIT 10
    """, nativeQuery = true)
    List<Object[]> countRfqsByCountryRaw();




    long countByStatus(RfqStatus status);
}