package eu.sshopencloud.marketplace.controllers.skg;

import eu.sshopencloud.marketplace.controllers.ErrorResponse;
import eu.sshopencloud.marketplace.services.skg.InvalidFilterException;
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
            InvalidFilterException.class
    })
    public ResponseEntity<Object> handleInvalidFilterException(Exception ex) {
        log.error("Exception", ex);
        ErrorResponse errorResponse = ErrorResponse
                .builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatusCode.valueOf(422).value()).error(ex.getMessage()).build();
        return ResponseEntity.status(HttpStatusCode.valueOf(422)).body(errorResponse);
    }

}
