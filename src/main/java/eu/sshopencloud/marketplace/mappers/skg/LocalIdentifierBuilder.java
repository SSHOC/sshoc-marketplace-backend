package eu.sshopencloud.marketplace.mappers.skg;

import eu.sshopencloud.marketplace.conf.SkgConfiguration;
import eu.sshopencloud.marketplace.dto.PaginatedResult;
import eu.sshopencloud.marketplace.model.skg.EntityType;
import eu.sshopencloud.marketplace.model.vocabularies.Concept;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

@Service
public class LocalIdentifierBuilder {

    private final SkgConfiguration skgConfiguration;

    public LocalIdentifierBuilder(SkgConfiguration skgConfiguration) {
        this.skgConfiguration = skgConfiguration;
    }

    public String buildGlobal(EntityType entityType){
        return skgConfiguration.getApiBaseUri() + "/skg/" + objectType(entityType);
    }

    public String buildForPrevPage(PaginatedResult paginatedResult, EntityType entityType){
        return skgConfiguration.getApiBaseUri() + "/skg/" + objectType(entityType) + "?page=" + (paginatedResult.getPage() - 1) + "&page_size=" + paginatedResult.getPerpage();
    }

    public String buildForNextPage(PaginatedResult paginatedResult, EntityType entityType){
        return skgConfiguration.getApiBaseUri() + "/skg/" + objectType(entityType) + "?page=" + (paginatedResult.getPage() + 1) + "&page_size=" + paginatedResult.getPerpage();
    }

    public String buildForFirstPage(PaginatedResult paginatedResult, EntityType entityType){
        return skgConfiguration.getApiBaseUri() + "/skg/" + objectType(entityType) + "?page=" + "1" + "&page_size=" + paginatedResult.getPerpage();
    }

    public String buildForLastPage(PaginatedResult paginatedResult, EntityType entityType){
        return skgConfiguration.getApiBaseUri() + "/skg/"+objectType(entityType)+"?page=" + paginatedResult.getPages() + "&page_size=" + paginatedResult.getPerpage();
    }

    public String buildForCurrentPage(PaginatedResult paginatedResult, EntityType entityType){
        return skgConfiguration.getApiBaseUri() + "/skg/"+objectType(entityType)+"?page=" + paginatedResult.getPage() + "&page_size=" + paginatedResult.getPerpage();
    }

    public String buildIdForActor(String id){
        return skgConfiguration.getApiBaseUri() + "/actors/" + id;
    }

    public String buildIdForTopic(Concept concept){
        return skgConfiguration.getApiBaseUri() + "/vocabularies/" + concept.getVocabulary().getCode() + "/concepts/" + concept.getCode();
    }

    public String buildForPrevPage(Page<?> paginatedResult, EntityType entityType){
        return skgConfiguration.getApiBaseUri() + "/skg/" + objectType(entityType) + "?page=" + (paginatedResult.getNumber()) + "&page_size=" + paginatedResult.getSize();
    }

    public String buildForCurrentPage(Page<?> paginatedResult, EntityType entityType){
        return skgConfiguration.getApiBaseUri() + "/skg/"+objectType(entityType)+"?page=" + (paginatedResult.getNumber() + 1) + "&page_size=" + paginatedResult.getSize();
    }

    public String buildForFirstPage(Page<?> paginatedResult, EntityType entityType){
        return skgConfiguration.getApiBaseUri() + "/skg/" + objectType(entityType) + "?page=" + "1" + "&page_size=" + paginatedResult.getSize();
    }

    public String buildForLastPage(Page<?> paginatedResult, EntityType entityType){
        return skgConfiguration.getApiBaseUri() + "/skg/"+objectType(entityType)+"?page=" + paginatedResult.getTotalPages() + "&page_size=" + paginatedResult.getSize();
    }

    public String buildForNextPage(Page<?> paginatedResult, EntityType entityType){
        return skgConfiguration.getApiBaseUri() + "/skg/" + objectType(entityType) + "?page=" + (paginatedResult.getNumber() + 2) + "&page_size=" + paginatedResult.getSize();
    }

    private String objectType(EntityType entityType){
        if(entityType == EntityType.PERSON) return "persons";
        if(entityType == EntityType.PRODUCT) return "products";
        if(entityType == EntityType.TOPIC) return "topics";
        return "null";
    }
}
