package eu.sshopencloud.marketplace.services.skg;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * A single SKG-IF filter, e.g. "cf.search.title:ocean" or "product_type:literature".
 * Multiple filters in the `filter` query parameter are comma-separated and combined with AND.
 */
public record SkgFilter(String key, String value) {

    private static final String CONVENIENCE_PREFIX = "cf.";

    /** Keys supported by this implementation. Extend as you implement more of the spec. */
    private static final Set<String> SUPPORTED_KEYS = Set.of(
            "cf.search.title"
//            "product_type",
//            "identifiers.id",
//            "identifiers.scheme",
//            "cf.search.title_abstract"
    );

    public SkgFilter {
        if (key == null || key.isBlank()) {
            throw new InvalidFilterException("Filter key must not be empty");
        }
        if (value == null || value.isBlank()) {
            throw new InvalidFilterException("Filter value must not be empty for key: " + key);
        }
        if (!SUPPORTED_KEYS.contains(key)) {
            throw new InvalidFilterException("Unsupported filter: " + key);
        }
    }

    /** True for cf.* filters (substring/text search), false for exact-match attribute filters. */
    public boolean isConvenienceFilter() {
        return key.startsWith(CONVENIENCE_PREFIX);
    }

    /**
     * Parses a raw `filter` query parameter value, e.g.
     * "cf.search.title:ocean,product_type:literature".
     * Returns an empty list when the parameter is absent or blank.
     */
    public static List<SkgFilter> parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }

        List<SkgFilter> filters = new ArrayList<>();
        for (String part : raw.split(",")) {
            int idx = part.indexOf(':'); // first colon only: values may contain colons (DOIs, URLs)
            if (idx <= 0) {
                throw new InvalidFilterException("Invalid filter, expected key:value but got: " + part);
            }
            filters.add(new SkgFilter(part.substring(0, idx).trim(),
                    part.substring(idx + 1).trim()));
        }
        return List.copyOf(filters);
    }
}
