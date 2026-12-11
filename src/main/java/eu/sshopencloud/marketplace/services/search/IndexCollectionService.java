package eu.sshopencloud.marketplace.services.search;

import eu.sshopencloud.marketplace.model.collections.Collection;
import eu.sshopencloud.marketplace.model.search.IndexCollection;
import eu.sshopencloud.marketplace.repositories.collections.CollectionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.SolrServerException;
import org.apache.solr.common.SolrInputDocument;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class IndexCollectionService {

    public static final String COLLECTION_NAME = "marketplace-collections";
    private final SolrClient solrClient;

    private final CollectionRepository collectionRepository;

    @Value("${marketplace.index.reindexCollectionsBatchSize}")
    private int reindexCollectionsBatchSize;

    public void indexCollection(Collection collection) {

        if (!collection.isVisible()) {
            // private collections must not appear in search results - make the
            // index agree with the collection's current state instead
            removeFromIndex(collection);
            return;
        }

        SolrInputDocument indexedCollection = IndexConverter.convertCollection(collection);

        try {
            solrClient.add(COLLECTION_NAME, indexedCollection);
            solrClient.commit(COLLECTION_NAME);
        } catch (SolrServerException | IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void indexCollections(List<Collection> collections) {
        List<SolrInputDocument> indexedCollections = new ArrayList<>();
        for (Collection collection : collections) {
            indexedCollections.add(IndexConverter.convertCollection(collection));
        }

        try {
            solrClient.add(COLLECTION_NAME, indexedCollections);
            solrClient.commit(COLLECTION_NAME);
        } catch (SolrServerException | IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Removes Solr document describing provided {@link Collection}
     * @param collection collection that should be removed from Solr index
     */
    public void removeFromIndex(Collection collection) {
        try {
            solrClient.deleteByQuery(COLLECTION_NAME, IndexCollection.ID_FIELD + ":" + collection.getId());
            solrClient.commit(IndexCollection.COLLECTION_NAME);
        } catch (SolrServerException | IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void clearCollectionIndex() {
        try {
            solrClient.deleteByQuery(COLLECTION_NAME, "*:*");
            solrClient.commit(COLLECTION_NAME);
        } catch (SolrServerException | IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void reindexCollections() {
        log.debug("Before collection reindex. Clearing index...");
        clearCollectionIndex();

        log.debug("Retrieving collections to reindex...");
        List<Collection> collectionsToReindex = collectionRepository.findAllCollectionsToReindex();

        long noOfCollections = collectionsToReindex.size();
        log.debug("{} collections retrieved. Starting reindexing process using batches of {} collections.", noOfCollections, reindexCollectionsBatchSize);

        long noOfReindexedCollections = 0;
        long noOfIteratedCollections = 0;
        List<Collection> batch = new ArrayList<>();
        for (Collection collection : collectionsToReindex) {
            noOfIteratedCollections++;
            batch.add(collection);
            if (noOfIteratedCollections % reindexCollectionsBatchSize == 0) {
                indexCollections(batch);
                noOfReindexedCollections += batch.size(); // size() should be equal to reindexCollectionsBatchSize
                batch.clear();
                log.debug("Reindexed {} of {} collections", noOfReindexedCollections, noOfCollections);
            }
        }

        if (!batch.isEmpty()) {
            indexCollections(batch);
            noOfReindexedCollections += batch.size();
            batch.clear();
            log.debug("Reindexed {} of {} collections", noOfReindexedCollections, noOfCollections);
        }

        log.debug("After collection reindex.");
    }
}
