package eu.sshopencloud.marketplace.conf.datetime;

import lombok.experimental.UtilityClass;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;

@UtilityClass
public class ApiDateTimeFormatter {

    public final String SIMPLE_DATE_FORMAT = "yyyy-MM-dd";

    public final String inputDateTimePattern = "yyyy-MM-dd'T'HH:mm:ss[.SSS][XXX][XX]";

    public final String inputDateTimeExample = "2000-02-29T20:02:00+0000";

    public final String outputDateTimePattern = "yyyy-MM-dd'T'HH:mm:ssXXX";

    public final String outputDateTimeExample = "2000-02-29T20:02:00Z";

    public final DateTimeFormatter INPUT_DATE_FORMATTER = DateTimeFormatter.ofPattern(inputDateTimePattern);
    public final DateTimeFormatter SIMPLE_DATE_FORMATTER = DateTimeFormatter.ofPattern(SIMPLE_DATE_FORMAT);


    public DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern(outputDateTimePattern);

    public String formatDateTime(ZonedDateTime date) {
        return date.format(dateTimeFormatter);
    }

    public String formatDateTimeAsUTC(Date date) {
        return ZonedDateTime.of(
            LocalDateTime.ofInstant(
                date.toInstant(),
                ZoneOffset.UTC
            ), ZoneOffset.UTC
        ).format(dateTimeFormatter);
    }

}
