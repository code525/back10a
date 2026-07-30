package freight.atexproject.repository;

import freight.atexproject.dtos.StatusCount;
import freight.atexproject.entity.Product;
import freight.atexproject.enums.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ProductRepository extends JpaRepository<Product, UUID> {

//    @Query("""
//        SELECT p FROM Product p
//        WHERE p.status = 'APPROVED'
//        AND (:category IS NULL OR LOWER(p.category) LIKE LOWER(CONCAT('%', CAST(:category AS string), '%')))
//        AND (:search IS NULL
//             OR LOWER(p.name)        LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
//             OR LOWER(p.description) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
//             OR LOWER(p.brand)       LIKE LOWER(CONCAT('%', CAST(:search AS string), '%')))
//        """)
//    Page<Product> findApprovedWithFilters(
//            @Param("category") String category,
//            @Param("search")   String search,
//            Pageable pageable
//    );

//    @Query("""
//    SELECT p FROM Product p
//    WHERE p.status = 'APPROVED'
//    AND (:category IS NULL OR LOWER(p.category) LIKE LOWER(CONCAT('%', CAST(:category AS string), '%')))
//    AND (:search IS NULL
//         OR LOWER(p.name)        LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
//         OR LOWER(p.category)    LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
//         OR LOWER(p.description) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
//         OR LOWER(p.brand)       LIKE LOWER(CONCAT('%', CAST(:search AS string), '%')))
//    """)
//    Page<Product> findApprovedWithFilters(
//            @Param("category") String category,
//            @Param("search")   String search,
//            Pageable pageable
//    );

    // ── Catalogue public avec fuzzy search ──────────────────────────
    @Query(value = """
        SELECT * FROM products p
        WHERE p.status = 'APPROVED'
        AND (
            CAST(:search AS text) IS NULL
            OR similarity(p.name,        CAST(:search AS text)) > 0.25
            OR similarity(p.category,    CAST(:search AS text)) > 0.25
            OR similarity(p.description, CAST(:search AS text)) > 0.25
            OR LOWER(p.name)        LIKE LOWER(CONCAT('%', CAST(:search AS text), '%'))
            OR LOWER(p.category)    LIKE LOWER(CONCAT('%', CAST(:search AS text), '%'))
            OR LOWER(p.description) LIKE LOWER(CONCAT('%', CAST(:search AS text), '%'))
        )
        ORDER BY GREATEST(
            similarity(p.name,        COALESCE(CAST(:search AS text), '')),
            similarity(p.category,    COALESCE(CAST(:search AS text), '')),
            similarity(p.description, COALESCE(CAST(:search AS text), ''))
        ) DESC
        """, nativeQuery = true)
    Page<Product> findApprovedWithFuzzySearch(
            @Param("search") String search,
            Pageable pageable
    );


    @Query("""
        SELECT p FROM Product p
        WHERE p.supplier.id = :supplierId
        AND (:status IS NULL OR p.status = :status)
        AND (:search IS NULL
             OR LOWER(p.name)     LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
             OR LOWER(p.category) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%')))
        """)
    Page<Product> findBySupplierWithFilters(
            @Param("supplierId") UUID supplierId,
            @Param("status")     ProductStatus status,
            @Param("search")     String search,
            Pageable pageable
    );

    @Query("""
        SELECT p FROM Product p
        WHERE (:status     IS NULL OR p.status      = :status)
        AND   (:supplierId IS NULL OR p.supplier.id = :supplierId)
        AND   (:search     IS NULL
               OR LOWER(p.name)     LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
               OR LOWER(p.category) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%')))
        """)
    Page<Product> findAllWithFilters(
            @Param("status")     ProductStatus status,
            @Param("supplierId") UUID supplierId,
            @Param("search")     String search,
            Pageable pageable
    );

    @Query("SELECT new freight.atexproject.dtos.StatusCount(CAST(p.status AS string), COUNT(p)) " +
            "FROM Product p GROUP BY p.status")
    List<StatusCount> countGroupByStatus();

    @Query("SELECT new freight.atexproject.dtos.StatusCount(CAST(p.status AS string), COUNT(p)) " +
            "FROM Product p WHERE p.supplier.id = :supplierId GROUP BY p.status")
    List<StatusCount> countGroupByStatusForSupplier(@Param("supplierId") UUID supplierId);



    long countByStatus(ProductStatus status);


    long countBySupplierId(UUID supplierId);
    long countBySupplierIdAndStatus(UUID supplierId, ProductStatus status);
}