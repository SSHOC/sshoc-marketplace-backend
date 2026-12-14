package eu.sshopencloud.marketplace.services.skg.topic;

import eu.sshopencloud.marketplace.dto.PageCoords;
import eu.sshopencloud.marketplace.mappers.skg.ItemToSkgMapper;
import eu.sshopencloud.marketplace.model.skg.JsonLdDocument;
import eu.sshopencloud.marketplace.model.vocabularies.Concept;
import eu.sshopencloud.marketplace.repositories.vocabularies.ConceptRepository;
import eu.sshopencloud.marketplace.services.skg.IdentifierExtractor;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TopicsService {

    private final ItemToSkgMapper itemToSkgMapper;
    private final ConceptRepository conceptRepository;


    public TopicsService(ItemToSkgMapper itemToSkgMapper, ConceptRepository conceptRepository) {
        this.itemToSkgMapper = itemToSkgMapper;
        this.conceptRepository = conceptRepository;
    }

    public JsonLdDocument getTopic(String identifier) {
        try {
            IdentifierExtractor.ConceptId vocabularyConcept = IdentifierExtractor.extractConceptId(identifier);

            Concept concept = conceptRepository.findById(
                    eu.sshopencloud.marketplace.model.vocabularies.ConceptId.builder().code(vocabularyConcept.code()).vocabulary(vocabularyConcept.vocabulary())
                            .build()).orElseThrow(() -> new EntityNotFoundException(
                    "Unable to find " + Concept.class.getName() + " with code " + vocabularyConcept.code() + " and vocabulary code "
                            + vocabularyConcept.vocabulary()));

            return itemToSkgMapper.toSkg(concept);
        } catch (Exception ex) {
            return itemToSkgMapper.empty();
        }
    }

    public JsonLdDocument getTopics(PageCoords pageData) {

        PageRequest pageRequest = PageRequest.of(pageData.getPage() - 1, pageData.getPerpage());

        Page<Concept> topics = conceptRepository.findConceptsByTypeCodes(List.of("activity", "keyword", "discipline"),
                pageRequest);

            return itemToSkgMapper.toSkgTopics(topics);
    }
}
