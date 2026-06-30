package freight.atexproject.repository;

import freight.atexproject.entity.SupplierProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SupplierProfileRepository extends JpaRepository<SupplierProfile, UUID> {

    Optional<SupplierProfile> findBySupplierId(UUID supplierId);

    boolean existsBySupplierId(UUID supplierId);

    @Query("""
            SELECT sp FROM SupplierProfile sp
            WHERE sp.supplier.id IN :supplierIds
            """)
    List<SupplierProfile> findBySupplierIds(@Param("supplierIds") List<UUID> supplierIds);

    @Query("""
            SELECT sp FROM SupplierProfile sp
            JOIN sp.categories c
            WHERE c = :category
            """)
    List<SupplierProfile> findByCategory(@Param("category") String category);
}