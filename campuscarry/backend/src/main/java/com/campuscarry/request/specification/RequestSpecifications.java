package com.campuscarry.request.specification;

import com.campuscarry.request.entity.Request;
import com.campuscarry.request.entity.RequestStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.Instant;

public final class RequestSpecifications {

    private RequestSpecifications() {
    }

    public static Specification<Request> hasStatus(RequestStatus status) {
        return (root, query, cb) -> status == null ? cb.conjunction() : cb.equal(root.get("status"), status);
    }

    public static Specification<Request> hasCategory(Integer categoryId) {
        return (root, query, cb) ->
                categoryId == null ? cb.conjunction() : cb.equal(root.get("category").get("id"), categoryId);
    }

    /** Case-insensitive substring match against title and description. */
    public static Specification<Request> matchesKeyword(String keyword) {
        return (root, query, cb) -> {
            if (keyword == null || keyword.isBlank()) {
                return cb.conjunction();
            }
            String pattern = "%" + keyword.trim().toLowerCase() + "%";
            Predicate titleMatch = cb.like(cb.lower(root.get("title")), pattern);
            Predicate descriptionMatch = cb.like(cb.lower(root.get("description")), pattern);
            Predicate brandMatch = cb.like(cb.lower(cb.coalesce(root.get("brandModel"), "")), pattern);
            return cb.or(titleMatch, descriptionMatch, brandMatch);
        };
    }

    public static Specification<Request> totalAmountGte(BigDecimal min) {
        return (root, query, cb) ->
                min == null ? cb.conjunction() : cb.greaterThanOrEqualTo(root.get("totalAmount"), min);
    }

    public static Specification<Request> totalAmountLte(BigDecimal max) {
        return (root, query, cb) ->
                max == null ? cb.conjunction() : cb.lessThanOrEqualTo(root.get("totalAmount"), max);
    }

    public static Specification<Request> deadlineBefore(Instant cutoff) {
        return (root, query, cb) ->
                cutoff == null ? cb.conjunction() : cb.lessThanOrEqualTo(root.get("deadline"), cutoff);
    }

    public static Specification<Request> deadlineAfter(Instant now) {
        return (root, query, cb) ->
                now == null ? cb.conjunction() : cb.greaterThanOrEqualTo(root.get("deadline"), now);
    }
}
