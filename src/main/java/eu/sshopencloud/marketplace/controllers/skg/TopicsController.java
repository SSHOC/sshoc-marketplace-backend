package eu.sshopencloud.marketplace.controllers.skg;

import eu.sshopencloud.marketplace.controllers.PageTooLargeException;
import eu.sshopencloud.marketplace.dto.PageCoords;
import eu.sshopencloud.marketplace.model.skg.JsonLdDocument;
import eu.sshopencloud.marketplace.services.skg.topic.TopicsService;
import eu.sshopencloud.marketplace.validators.PageCoordsValidator;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController("skgTopicsController")
@RequestMapping("/skg/topics")
@Tag(name = "SKG-IF")
public class TopicsController {

    private final PageCoordsValidator pageCoordsValidator;
    private final TopicsService topicsService;


    public TopicsController(@Qualifier("skgPageCoordsValidator") PageCoordsValidator pageCoordsValidator, TopicsService topicsService) {
        this.pageCoordsValidator = pageCoordsValidator;
        this.topicsService = topicsService;
    }

    @Operation(summary = "Get all tools or services by its persistentId in SKG format")
    @GetMapping(produces = "application/ld+json")
    public ResponseEntity<JsonLdDocument> getProducts(
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "page_size", required = false) Integer pageSize) throws PageTooLargeException {

        PageCoords pageData = pageCoordsValidator.validate(page, pageSize);

        return ResponseEntity.ok(topicsService.getTopics(pageData));
    }

    @Operation(summary = "Get single topics by its persistentId in SKG format")
    @GetMapping(path = "/{*identifier}", produces = "application/ld+json")
    public ResponseEntity<JsonLdDocument> getProduct(@PathVariable("identifier") String identifier) {
        JsonLdDocument researchProduct = topicsService.getTopic(identifier);
        if (researchProduct.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(researchProduct);
        } else {
            return ResponseEntity.ok(researchProduct);
        }
    }
}
