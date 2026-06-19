package freight.atexproject.repository;

import freight.atexproject.entity.AdminValidation;
import freight.atexproject.enums.ValidationStatus;
import freight.atexproject.enums.ValidationType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface AdminValidationRepository extends JpaRepository<AdminValidation, UUID> {

    boolean existsByTargetIdAndTypeAndStatusIn(
            UUID targetId,
            ValidationType type,
            java.util.List<ValidationStatus> statuses
    );

    @Query("""
            SELECT v FROM AdminValidation v
            WHERE (:status    IS NULL OR v.status    = :status)
            AND   (:type      IS NULL OR v.type      = :type)
            AND   (:targetId  IS NULL OR v.targetId  = :targetId)
            AND   (:search    IS NULL
                   OR LOWER(v.subject)         LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(v.targetReference) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<AdminValidation> findAllWithFilters(
            @Param("status")   ValidationStatus status,
            @Param("type")     ValidationType type,
            @Param("targetId") UUID targetId,
            @Param("search")   String search,
            Pageable pageable
    );

    @Query("""
            SELECT v FROM AdminValidation v
            WHERE v.requester.id = :requesterId
            AND (:status IS NULL OR v.status = :status)
            AND (:type   IS NULL OR v.type   = :type)
            """)
    Page<AdminValidation> findByRequesterWithFilters(
            @Param("requesterId") UUID requesterId,
            @Param("status")      ValidationStatus status,
            @Param("type")        ValidationType type,
            Pageable pageable
    );

    @Query("""
            SELECT v FROM AdminValidation v
            WHERE v.validator.id = :validatorId
            AND (:status IS NULL OR v.status = :status)
            AND (:type   IS NULL OR v.type   = :type)
            """)
    Page<AdminValidation> findByValidatorWithFilters(
            @Param("validatorId") UUID validatorId,
            @Param("status")      ValidationStatus status,
            @Param("type")        ValidationType type,
            Pageable pageable
    );

    long countByStatus(ValidationStatus status);

    long countByValidatorIdAndStatus(UUID validatorId, ValidationStatus status);
}