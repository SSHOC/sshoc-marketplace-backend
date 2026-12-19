package eu.sshopencloud.marketplace.controllers.skg;

import eu.sshopencloud.marketplace.controllers.PageTooLargeException;
import eu.sshopencloud.marketplace.dto.PageCoords;
import eu.sshopencloud.marketplace.model.skg.JsonLdDocument;
import eu.sshopencloud.marketplace.services.skg.ProductFiltersService;
import eu.sshopencloud.marketplace.services.skg.SkgFilters;
import eu.sshopencloud.marketplace.services.skg.SkgResearchProductService;
import eu.sshopencloud.marketplace.validators.PageCoordsValidator;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Provides read-only access to the marketplace {@link eu.sshopencloud.marketplace.model.tools.Tool}s
 * wrapped in SKG-IF Research Product entity: <a href="https://skg-if.github.io/interoperability-framework/docs/research-product.html">Research product</a>
 */
@RestController("skgResearchProductsController")
@RequestMapping("/skg/products")
@Tag(name = "SKG-IF")
public class ProductsController {

    private final SkgResearchProductService researchProductService;
    private final PageCoordsValidator pageCoordsValidator;
    private final ProductFiltersService productFiltersService;

    public ProductsController(SkgResearchProductService researchProductService, @Qualifier("skgPageCoordsValidator") PageCoordsValidator pageCoordsValidator, ProductFiltersService productFiltersService){
        this.researchProductService = researchProductService;
        this.pageCoordsValidator = pageCoordsValidator;
        this.productFiltersService = productFiltersService;
    }

    @Operation(summary = "Get all tools or services by its persistentId in SKG format")
    @GetMapping(produces = "application/ld+json")
    public ResponseEntity<JsonLdDocument> getProducts(
            @RequestParam(value = "filter", required = false) String filter,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "page_size", required = false) Integer pageSize) throws PageTooLargeException {
        PageCoords pageData = pageCoordsValidator.validate(page, pageSize);

        SkgFilters filters = productFiltersService.parse(filter);
        JsonLdDocument researchProducts = researchProductService.getResearchProducts(pageData, filters);
        if (researchProducts.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(researchProductService.getResearchProducts(pageData, filters));
        } else {
            return ResponseEntity.ok(researchProductService.getResearchProducts(pageData, filters));
        }
    }

    @Operation(summary = "Get single tool or service by its persistentId in SKG format")
    @GetMapping(path = "/{*identifier}", produces = "application/ld+json")
    public ResponseEntity<JsonLdDocument> getProduct(@PathVariable("identifier") String identifier) {
        JsonLdDocument researchProduct = researchProductService.getResearchProduct(identifier);
        if (researchProduct.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(researchProduct);
        } else {
            return ResponseEntity.ok(researchProduct);
        }
    }
}
