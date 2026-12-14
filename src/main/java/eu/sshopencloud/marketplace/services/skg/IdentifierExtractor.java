package eu.sshopencloud.marketplace.services.skg;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class IdentifierExtractor {

    // Matches the last path segment of a URL, ignoring trailing slashes,
    // query strings and fragments.
    private static final Pattern URL_LAST_SEGMENT =
            Pattern.compile("https?://[^/]+/(?:.*/)?([^/?#]+)");

    private static final Pattern CONCEPT_PATTERN =
            Pattern.compile("/vocabularies/([^/]+)/concepts/([^/?#]+)");

    private IdentifierExtractor() {
    }

    /**
     * Extracts the bare identifier (e.g. "87wJWo") from either:
     *  - the identifier itself:  "87wJWo"
     *  - a full URL:             "https://marketplace.sshopencloud.eu/tool-or-service/87wJWo"
     *
     * @param input raw identifier or URL
     * @return the bare identifier
     * @throws IllegalArgumentException if the input is null/blank or no identifier can be found
     */
    public static String extractPersistentId(String input) {
        input = input.replaceFirst("^/+", "");   // remove leading slash(es)

        if (input == null || input.isBlank()) {
            throw new IllegalArgumentException("Identifier must not be null or blank");
        }

        String trimmed = input.trim();

        // Case 1: already a bare identifier (no slashes)
        if (!trimmed.contains("/")) {
            return trimmed;
        }

        // Case 2: URL – take the last path segment
        Matcher matcher = URL_LAST_SEGMENT.matcher(trimmed);
        if (matcher.matches()) {
            return matcher.group(1);
        }

        throw new IllegalArgumentException("Cannot extract identifier from: " + input);
    }

    /**
     * Record containing {@link eu.sshopencloud.marketplace.model.vocabularies.Concept} identifier
     * @param vocabulary
     * @param code
     */
    public record ConceptId(String vocabulary, String code) {}

    /**
     * Extracts identifier of the concept from URL like the following:
     * <a href="https://marketplace-api.sshopencloud.eu/vocabularies/tadirah-activity/concepts/7">https://marketplace-api.sshopencloud.eu/vocabularies/tadirah-activity/concepts/7</a>
     *
     * @param input url that will be parsed
     * @return instance of {@link ConceptId} record containing code and vocabulary for given {@link eu.sshopencloud.marketplace.model.vocabularies.Concept}
     */
    public static ConceptId extractConceptId(String input) {
        if (input == null) {
            throw new IllegalArgumentException("URL must not be null");
        }

        Matcher matcher = CONCEPT_PATTERN.matcher(input);
        if (!matcher.find()) {
            throw new IllegalArgumentException("Unexpected URL format: " + input);
        }
        return new ConceptId(matcher.group(1), matcher.group(2));

    }
}
