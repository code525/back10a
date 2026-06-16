package freight.atexproject.repository;

import freight.atexproject.entity.Rfq;
import freight.atexproject.enums.RfqPriority;
import freight.atexproject.enums.RfqStatus;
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

    /** Pour un buyer spécifique (ex-findByBuyerWithFilters) */
    public static Specification<Rfq> forBuyer(
            UUID buyerId, RfqStatus status, RfqPriority priority, String search) {

        // ✅ anyOf() remplace Specification.where().and().and()...
        return Specification.anyOf(
                hasBuyer(buyerId),
                hasStatus(status),
                hasPriority(priority),
                matchesSearch(search)
        );
    }

    /** Pour l'admin — tous les RFQs (ex-findAllWithFilters) */
    public static Specification<Rfq> forAdmin(
            RfqStatus status, RfqPriority priority,
            UUID buyerId, String search, LocalDateTime deadlineBefore) {

        return Specification.anyOf(
                hasStatus(status),
                hasPriority(priority),
                hasBuyer(buyerId),
                matchesSearch(search),
                deadlineBefore(deadlineBefore)
        );
    }
}