package eu.sshopencloud.marketplace.repositories.search;

import eu.sshopencloud.marketplace.model.search.IndexCollection;
import eu.sshopencloud.marketplace.services.search.query.SearchQueryCriteria;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.SolrQuery;
import org.apache.solr.client.solrj.SolrRequest;
import org.apache.solr.client.solrj.SolrServerException;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.util.List;

@Repository
@RequiredArgsConstructor
@Slf4j
public class SearchCollectionRepository {

    private static final List<String> SEARCH_COLLECTION_RESPONSE_FIELDS = List.of(
            IndexCollection.ID_FIELD,
            IndexCollection.TITLE_FIELD,
            IndexCollection.DESCRIPTION_FIELD,
            IndexCollection.VISIBLE_FIELD,
            IndexCollection.RECOMMENDED_FIELD,
            IndexCollection.ITEMS_COUNT_FIELD,
            IndexCollection.CREATED_AT_FIELD,
            IndexCollection.UPDATED_AT_FIELD,
            IndexCollection.OWNER_NAME_FIELD);

    private final SolrClient solrClient;

    public QueryResponse findByQuery(SearchQueryCriteria queryCriteria, Pageable pageable, Boolean recommended) {

        SolrQuery solrQuery = new SolrQuery(queryCriteria.getQueryCriteria());
        SEARCH_COLLECTION_RESPONSE_FIELDS.forEach(solrQuery::addField);
        solrQuery.setRows(pageable.getPageSize());
        solrQuery.setStart((pageable.getPageNumber()) * pageable.getPageSize());
        solrQuery.addFilterQuery(createVisibilityFilter());
        if (Boolean.TRUE.equals(recommended)) {
            solrQuery.addFilterQuery(createRecommendedFilter(recommended));
        }

        try {
            return solrClient.query(IndexCollection.COLLECTION_NAME, solrQuery, SolrRequest.METHOD.POST);
        } catch (SolrServerException | IOException e) {
            throw new RuntimeException(e);
        }
    }

    private String createRecommendedFilter(boolean recommended) {
        return IndexCollection.RECOMMENDED_FIELD + ":" + recommended;
    }

    private String createVisibilityFilter() {
        // collections index only contains public collections (see
        // IndexCollectionService.indexCollection) - this filter is defence in
        // depth for the privacy boundary, not the primary mechanism
        return IndexCollection.VISIBLE_FIELD + ":true";
    }
}
