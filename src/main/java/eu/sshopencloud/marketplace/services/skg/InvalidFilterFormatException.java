package eu.sshopencloud.marketplace.services.skg;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Exception that handles cases where provided filter format doesn't conform to the specification.
 * Example incorrect filter format: <b>filter=ge</b>
 *
 * @implSpec  https://skg-if.github.io/api/openapi/ver/current/skg-if-openapi.yaml
 */
@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidFilterFormatException extends RuntimeException {

    public InvalidFilterFormatException(String message) {
        super(message);
    }
}
