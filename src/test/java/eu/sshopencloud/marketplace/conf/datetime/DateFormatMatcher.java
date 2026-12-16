package eu.sshopencloud.marketplace.conf.datetime;

import org.hamcrest.Description;
import org.hamcrest.Matcher;
import org.hamcrest.TypeSafeMatcher;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

public class DateFormatMatcher extends TypeSafeMatcher<String> {

    private final DateTimeFormatter formatter;
    private final String pattern;

    public DateFormatMatcher(String pattern) {
        this.pattern = pattern;
        // STRICT resolver prevents invalid dates like Feb 30 from passing
        this.formatter = DateTimeFormatter.ofPattern(pattern)
                .withResolverStyle(ResolverStyle.STRICT);
    }

    @Override
    protected boolean matchesSafely(String item) {
        try {
            formatter.parse(item);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    @Override
    protected void describeMismatchSafely(String item, Description description) {
        try {
            formatter.parse(item);
            description.appendText("was ").appendValue(item);
        } catch (DateTimeParseException e) {
            description.appendText("was ").appendValue(item)
                    .appendText(", which the formatter rejected: ")
                    .appendText(e.getMessage());
        }
    }

    @Override
    public void describeTo(Description description) {
        description.appendText("a valid date matching pattern ").appendValue(pattern);
    }

    public static Matcher<String> hasDateFormat(String pattern) {
        return new DateFormatMatcher(pattern);
    }
}
