package freight.atexproject.repository;

import freight.atexproject.entity.QuotationNegotiation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface QuotationNegotiationRepository extends JpaRepository<QuotationNegotiation, UUID> {

    List<QuotationNegotiation> findByQuotationIdOrderByCreatedAtAsc(UUID quotationId);

    Optional<QuotationNegotiation> findFirstByQuotationIdOrderByCreatedAtDesc(UUID quotationId);
}