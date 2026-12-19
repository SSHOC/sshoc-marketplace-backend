package eu.sshopencloud.marketplace.controllers.skg;

import eu.sshopencloud.marketplace.conf.SkgConfiguration;
import eu.sshopencloud.marketplace.services.skg.InvalidFilterException;
import eu.sshopencloud.marketplace.services.skg.InvalidFilterFormatException;
import eu.sshopencloud.marketplace.services.skg.SkgFilter;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.time.LocalDateTime;

@ControllerAdvice(assignableTypes = {ProductsController.class})
@Order(Ordered.HIGHEST_PRECEDENCE)
@Slf4j
public class SkgExceptionHandler {

    @ExceptionHandler(value = {
            InvalidFilterFormatException.class
    })
    public ResponseEntity<Object> handleInvalidFilterFormatException(InvalidFilterFormatException ex, HttpServletRequest request) {
        log.error("Exception", ex);
        return ResponseEntity
                .status(HttpStatusCode.valueOf(422))
                .body(
                        new SkgFilterExceptionBody("Invalid filter format. Expected format is 'key1:value1,key2:value2,...", callerFullUrl(request)));
    }

    @ExceptionHandler(value = {
            InvalidFilterException.class
    })
    public ResponseEntity<Object> handleInvalidFilterException(InvalidFilterException ex, HttpServletRequest request) {
        log.error("Exception", ex);

        return ResponseEntity.status(HttpStatusCode.valueOf(422))
                .body(
                        new SkgFilterExceptionBody("The filter " + ex.getMessage() + " is not supported by this implementation, valid filters are " + SkgFilter.SUPPORTED_KEYS, callerFullUrl(request)));
    }

    public String callerFullUrl(HttpServletRequest request) {
        StringBuffer url = request.getRequestURL();
        String query = request.getQueryString();
        return (query == null) ? url.toString() : url + "?" + query;
    }
}

record SkgFilterExceptionBody(String type, int status, String detail, String instance) {

    private static final String TYPE = "about:blank";
    private static final int STATUS = 422;

    SkgFilterExceptionBody(String detail, String instance) {
        this(TYPE, STATUS, detail, instance);
    }
}
