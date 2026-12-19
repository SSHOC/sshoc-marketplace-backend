package eu.sshopencloud.marketplace.mappers.skg;

import eu.sshopencloud.marketplace.conf.SkgConfiguration;
import eu.sshopencloud.marketplace.dto.PaginatedResult;
import eu.sshopencloud.marketplace.model.skg.EntityType;
import eu.sshopencloud.marketplace.model.vocabularies.Concept;
import eu.sshopencloud.marketplace.services.skg.SkgFilters;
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

    public String buildGlobal(EntityType entityType, SkgFilters filters){
        if(filters.getFilters().isEmpty()){
            return skgConfiguration.getApiBaseUri() + "/skg/" + objectType(entityType);
        }else{
            return skgConfiguration.getApiBaseUri() + "/skg/" + objectType(entityType) + "?" + filters;
        }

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
        return buildForPrevPage(paginatedResult, entityType, new SkgFilters());
    }

    public String buildForPrevPage(Page<?> paginatedResult, EntityType entityType, SkgFilters filters){
        if(filters.getFilters().isEmpty()){
            return skgConfiguration.getApiBaseUri() + "/skg/" + objectType(entityType) + "?page=" + (paginatedResult.getNumber()) + "&page_size=" + paginatedResult.getSize();
        }else{
            return skgConfiguration.getApiBaseUri() + "/skg/" + objectType(entityType) + "?page=" + (paginatedResult.getNumber()) + "&page_size=" + paginatedResult.getSize() + "&" + filters;
        }
    }

    public String buildForCurrentPage(Page<?> paginatedResult, EntityType entityType){
        return buildForCurrentPage(paginatedResult, entityType, new SkgFilters());
    }

    public String buildForCurrentPage(Page<?> paginatedResult, EntityType entityType, SkgFilters filters){
        if(filters.getFilters().isEmpty()){
            return skgConfiguration.getApiBaseUri() + "/skg/"+objectType(entityType)+"?page=" + (paginatedResult.getNumber() + 1) + "&page_size=" + paginatedResult.getSize();
        }else{
            return skgConfiguration.getApiBaseUri() + "/skg/"+objectType(entityType)+"?page=" + (paginatedResult.getNumber() + 1) + "&page_size=" + paginatedResult.getSize() + "&" + filters;
        }
    }

    public String buildForFirstPage(Page<?> paginatedResult, EntityType entityType){
        return buildForFirstPage(paginatedResult, entityType, new SkgFilters());
    }

    public String buildForFirstPage(Page<?> paginatedResult, EntityType entityType, SkgFilters filters){
        if(filters.getFilters().isEmpty()){
            return skgConfiguration.getApiBaseUri() + "/skg/" + objectType(entityType) + "?page=" + "1" + "&page_size=" + paginatedResult.getSize();
        }else{
            return skgConfiguration.getApiBaseUri() + "/skg/" + objectType(entityType) + "?page=" + "1" + "&page_size=" + paginatedResult.getSize() + "&" + filters;
        }
    }

    public String buildForLastPage(Page<?> paginatedResult, EntityType entityType) {
        return buildForLastPage(paginatedResult, entityType, new SkgFilters());
    }

    public String buildForLastPage(Page<?> paginatedResult, EntityType entityType, SkgFilters filters) {
        if (paginatedResult.getNumberOfElements() == 0) {
            if (filters.getFilters().isEmpty()) {
                return skgConfiguration.getApiBaseUri() + "/skg/" + objectType(entityType) + "?page=1&page_size=" + paginatedResult.getSize();
            } else {
                return skgConfiguration.getApiBaseUri() + "/skg/" + objectType(entityType) + "?page=1&page_size=" + paginatedResult.getSize() + "&" + filters;
            }
        } else {
            if (filters.getFilters().isEmpty()) {
                return skgConfiguration.getApiBaseUri() + "/skg/" + objectType(entityType) + "?page=" + paginatedResult.getTotalPages() + "&page_size=" + paginatedResult.getSize();
            } else {
                return skgConfiguration.getApiBaseUri() + "/skg/" + objectType(entityType) + "?page=" + paginatedResult.getTotalPages() + "&page_size=" + paginatedResult.getSize() + "&" + filters;
            }
        }
    }

    public String buildForNextPage(Page<?> paginatedResult, EntityType entityType){
        return buildForPrevPage(paginatedResult, entityType, new SkgFilters());
    }

    public String buildForNextPage(Page<?> paginatedResult, EntityType entityType, SkgFilters filters){
        if(filters.getFilters().isEmpty()){
            return skgConfiguration.getApiBaseUri() + "/skg/" + objectType(entityType) + "?page=" + (paginatedResult.getNumber() + 2) + "&page_size=" + paginatedResult.getSize();
        }else{
            return skgConfiguration.getApiBaseUri() + "/skg/" + objectType(entityType) + "?page=" + (paginatedResult.getNumber() + 2) + "&page_size=" + paginatedResult.getSize() + "&" + filters;
        }
    }

    private String objectType(EntityType entityType){
        if(entityType == EntityType.PERSON) return "persons";
        if(entityType == EntityType.PRODUCT) return "products";
        if(entityType == EntityType.TOPIC) return "topics";
        return "null";
    }
}
