package freight.atexproject.repository;

import freight.atexproject.entity.Rfq;
import freight.atexproject.entity.User;
import freight.atexproject.enums.RfqPriority;
import freight.atexproject.enums.RfqStatus;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.UUID;

public final class RfqSpecification {

    private RfqSpecification() {}

    // ── Filtres atomiques ────────────────────────────────────────────

    public static Specification<Rfq> hasBuyer(UUID buyerId) {
        return (root, query, cb) ->
                buyerId == null ? null : cb.equal(root.get("buyer").get("id"), buyerId);
    }

    public static Specification<Rfq> hasStatus(RfqStatus status) {
        return (root, query, cb) ->
                status == null ? null : cb.equal(root.get("status"), status);
    }

    public static Specification<Rfq> hasPriority(RfqPriority priority) {
        return (root, query, cb) ->
                priority == null ? null : cb.equal(root.get("priority"), priority);
    }

    public static Specification<Rfq> deadlineBefore(LocalDateTime deadline) {
        return (root, query, cb) ->
                deadline == null ? null
                        : cb.lessThanOrEqualTo(root.get("submissionDeadline"), deadline);
    }

    public static Specification<Rfq> matchesSearch(String search) {
        return (root, query, cb) -> {
            if (search == null || search.isBlank()) return null;
            String pattern = "%" + search.toLowerCase() + "%";
            return cb.or(
                    cb.like(cb.lower(root.get("title")),           pattern),
                    cb.like(cb.lower(root.get("referenceNumber")), pattern)
            );
        };
    }

    // ── Specs composées — nouvelle API 3.5.0 ────────────────────────

    /** Pour un buyer spécifique */
    public static Specification<Rfq> forBuyer(
            UUID buyerId, RfqStatus status, RfqPriority priority, String search) {

        return Specification.allOf(
                hasBuyer(buyerId),      // toujours non-null ici
                hasStatus(status),
                hasPriority(priority),
                matchesSearch(search)
        );
    }

    /** Pour l'admin */
    public static Specification<Rfq> forAdmin(
            RfqStatus status, RfqPriority priority,
            UUID buyerId, String search, LocalDateTime deadlineBefore) {

        return Specification.allOf(
                hasStatus(status),
                hasPriority(priority),
                hasBuyer(buyerId),
                matchesSearch(search),
                deadlineBefore(deadlineBefore)
        );
    }

    public static Specification<Rfq> visibleToSupplier(UUID supplierId) {
        return (root, query, cb) -> {
            if (supplierId == null) return null;

            query.distinct(true); // évite les doublons dus au LEFT JOIN

            Join<Rfq, User> targetedJoin = root.join("targetedSuppliers", JoinType.LEFT);

            Predicate isPublic    = cb.isEmpty(root.get("targetedSuppliers"));
            Predicate isTargeted  = cb.equal(targetedJoin.get("id"), supplierId);

            return cb.or(isPublic, isTargeted);
        };
    }

    public static Specification<Rfq> forSupplier(UUID supplierId) {
        return Specification.allOf(
                hasStatus(RfqStatus.PUBLISHED),
                visibleToSupplier(supplierId)
        );
    }
}