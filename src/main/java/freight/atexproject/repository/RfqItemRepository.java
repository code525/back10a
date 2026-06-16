package freight.atexproject.repository;


import freight.atexproject.entity.RfqItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RfqItemRepository extends JpaRepository<RfqItem, UUID> {

    List<RfqItem> findByRfqIdOrderByItemNumber(UUID rfqId);

    void deleteByRfqId(UUID rfqId);

    @Query("SELECT MAX(i.itemNumber) FROM RfqItem i WHERE i.rfq.id = :rfqId")
    Optional<Integer> findMaxItemNumberByRfqId(@Param("rfqId") UUID rfqId);
}