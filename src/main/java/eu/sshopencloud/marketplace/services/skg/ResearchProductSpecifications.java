package eu.sshopencloud.marketplace.services.skg;

import eu.sshopencloud.marketplace.model.items.ItemStatus;
import jakarta.persistence.criteria.*;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;

public final class ResearchProductSpecifications {

    private ResearchProductSpecifications() {}

    public static <T> Specification<T> latestApproved() {
        return (root, query, cb) -> {
            Join<Object, Object> item = root.join("versionedItem");
            return cb.and(
                    cb.equal(root.get("status"), ItemStatus.APPROVED),   // if status is an enum, use the enum constant
                    cb.isTrue(item.get("active"))
            );
        };
    }

    /** Orders results by id ascending (database-level sorting). */
    public static <T> Specification<T> sortByIdAsc() {
        return (root, query, cb) -> {
            // Skip for count queries (used by paging): ordering there is pointless
            // and fails on some databases.
            if (query != null && !Long.class.equals(query.getResultType())
                    && !long.class.equals(query.getResultType())) {
                query.orderBy(cb.asc(root.get("id")));
            }
            return cb.conjunction();   // no extra predicate
        };
    }

    /** Eagerly loads ItemContributor entities (LEFT JOIN FETCH) so they are filled in on the result. */
    public static <T> Specification<T> fetchContributors() {
        return (root, query, cb) -> {
            // Fetch joins are invalid in count queries, so skip them there.
            if (!isCountQuery(query)) {
                root.fetch("contributors", JoinType.LEFT);
                query.distinct(true);   // one row per contributor -> collapse to one per entity
            }
            return cb.conjunction();
        };
    }

    public static <T> Specification<T> from(List<SkgFilter> filters) {
        Specification<T> spec = latestApproved();
        for (SkgFilter f : filters) {
            spec = spec.and(forFilter(f));
        }
        return spec.and(fetchContributors()).and(sortByIdAsc());
    }

    private static <T> Specification<T> forFilter(SkgFilter f) {
        return switch (f.key()) {
            case "cf.search.title" ->
                    containsIgnoreCase("label", f.value());

            case "cf.search.title_abstract" -> {
                Specification<T> title = containsIgnoreCase("title", f.value());
                Specification<T> abstr = containsIgnoreCase("description", f.value());
                yield title.or(abstr);
            }

            case "product_type" ->
                    (root, query, cb) -> cb.equal(root.get("productType"), f.value());

            case "identifiers.scheme" -> identifierExists("scheme", f.value());
            case "identifiers.id"     -> identifierExists("value", f.value());

            default -> throw new InvalidFilterException("Unsupported filter: " + f.key());
        };
    }

    private static <T> Specification<T> containsIgnoreCase(String attribute, String value) {
        return (root, query, cb) -> cb.like(
                cb.lower(root.get(attribute)),
                "%" + escapeLike(value.toLowerCase()) + "%",
                '\\');
    }

    /** EXISTS subquery so one-to-many joins don't duplicate rows or break paging. */
    private static <T> Specification<T> identifierExists(String attribute, String value) {
        return (root, query, cb) -> {
            Subquery<Long> sub = query.subquery(Long.class);
            Root<T> subRoot = sub.correlate(root);
            Join<T, Object> ids = subRoot.join("identifiers");
            sub.select(cb.literal(1L)).where(cb.equal(ids.get(attribute), value));
            return cb.exists(sub);
        };
    }

    private static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static boolean isCountQuery(CriteriaQuery<?> query) {
        Class<?> type = query.getResultType();
        return Long.class.equals(type) || long.class.equals(type);
    }
}