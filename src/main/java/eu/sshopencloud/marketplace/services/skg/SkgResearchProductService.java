package eu.sshopencloud.marketplace.services.skg;

import eu.sshopencloud.marketplace.dto.PageCoords;
import eu.sshopencloud.marketplace.dto.tools.ToolDto;
import eu.sshopencloud.marketplace.mappers.skg.ItemToSkgMapper;
import eu.sshopencloud.marketplace.model.skg.JsonLdDocument;
import eu.sshopencloud.marketplace.model.tools.Tool;
import eu.sshopencloud.marketplace.repositories.items.ToolRepository;
import eu.sshopencloud.marketplace.services.items.ToolService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;


/**
 * Responsible for generating SKK-IF Research product entities based on the SSHOM entities (tool or service)
 */
@Service
@Transactional
@Slf4j
public class SkgResearchProductService {

    private final ToolService toolService;
    private final ToolRepository toolRepository;
    private final ItemToSkgMapper itemToSkgMapper;

    public SkgResearchProductService(ToolService toolService, ToolRepository toolRepository, ItemToSkgMapper itemToSkgMapper) {
        this.toolService = toolService;
        this.toolRepository = toolRepository;
        this.itemToSkgMapper = itemToSkgMapper;
    }

    public JsonLdDocument getResearchProduct(String identifier) {
        try {
            String persistentId = IdentifierExtractor.extractPersistentId(identifier);
            ToolDto latestTool = toolService.getLatestTool(persistentId, false, true, false);
            return itemToSkgMapper.toSkg(latestTool);
        } catch (Exception ex) {
            return itemToSkgMapper.empty();
        }
    }

    public JsonLdDocument getResearchProducts(PageCoords pageData, List<SkgFilter> filters) {
        try {
            PageRequest pageRequest = PageRequest.of(pageData.getPage() - 1, pageData.getPerpage());
            Page<Tool> result = toolRepository.findAll(ResearchProductSpecifications.from(filters), pageRequest);
            return itemToSkgMapper.toSkg(result);
        } catch (Exception ex) {
            return itemToSkgMapper.empty();
        }
    }
}
