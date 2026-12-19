package eu.sshopencloud.marketplace.services.skg;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Exception that handles cases where provided filter is not supported by the application
 * Example incorrect filter format: <b>filter=cf.search.wrong:ge</b>
 *
 * @implSpec  https://skg-if.github.io/api/openapi/ver/current/skg-if-openapi.yaml
 */
@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidFilterException extends RuntimeException {
    public InvalidFilterException(String message) {
        super(message);
    }
}
