package freight.atexproject.repository;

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
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RfqRepository extends JpaRepository<Rfq, UUID>, JpaSpecificationExecutor<Rfq> {

    boolean existsByReferenceNumber(String referenceNumber);

    Optional<Rfq> findByReferenceNumber(String referenceNumber);


    @Query("SELECT COUNT(r) FROM Rfq r WHERE r.buyer.id = :buyerId AND r.status = :status")
    long countByBuyerIdAndStatus(@Param("buyerId") UUID buyerId, @Param("status") RfqStatus status);
}