package eu.sshopencloud.marketplace.controllers.search;

import eu.sshopencloud.marketplace.conf.TestJsonMapper;
import eu.sshopencloud.marketplace.conf.auth.LogInTestClient;
import eu.sshopencloud.marketplace.conf.datetime.ApiDateTimeFormatter;
import eu.sshopencloud.marketplace.controllers.collections.CollectionControllerTest;
import eu.sshopencloud.marketplace.dto.collections.CollectionCreationDto;
import eu.sshopencloud.marketplace.dto.collections.CollectionDto;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static eu.sshopencloud.marketplace.conf.datetime.DateFormatMatcher.hasDateFormat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.common.SolrDocument;

/**
 * Contains tests for {@link SearchController} related with {@link eu.sshopencloud.marketplace.model.collections.Collection} entities
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
@DirtiesContext
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.MethodName.class)
@Transactional
class CollectionsSearchControllerITCase extends CollectionControllerTest {

    @Autowired
    private SolrClient solrClient;

    private String CONTRIBUTOR_JWT;
    private String MODERATOR_JWT;
    private String ADMINISTRATOR_JWT;

    @BeforeEach
    void init() throws Exception {
        CONTRIBUTOR_JWT = LogInTestClient.getJwt(mvc, "Contributor", "q1w2e3r4t5");
        MODERATOR_JWT = LogInTestClient.getJwt(mvc, "Moderator", "q1w2e3r4t5");
        ADMINISTRATOR_JWT = LogInTestClient.getJwt(mvc, "Administrator", "q1w2e3r4t5");
    }

    @Test
    void shouldReturnOnlyPubicCollectionsForAnonymousUser() throws Exception {

        //given
        //create public collection
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Public collection");
        collection.setDescription("Public collection description");
        collection.setVisible(true);

        CollectionDto publicCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //create private collection
        collection = new CollectionCreationDto();
        collection.setTitle("Private collection");
        collection.setDescription("Private collection description");
        collection.setVisible(false);

        CollectionDto privateCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //then
        mvc.perform(get("/api/collection-search?q=*")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("collections", Matchers.hasSize(1)))
                .andExpect(jsonPath("collections[0].title", is("Public collection")))
                .andExpect(jsonPath("collections[0].description", is("Public collection description")))
                .andExpect(jsonPath("collections[0].itemsCount", is(0)))
                .andExpect(jsonPath("collections[0].createdAt").exists())
                .andExpect(jsonPath("collections[0].updatedAt").exists());

        //cleanup
        removeCollection(publicCollection.getId(), CONTRIBUTOR_JWT);
        removeCollection(privateCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldReturnOnlyPubicCollectionsAndUserOwnedPrivateCollections() throws Exception {

        //given
        //create public collection
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Public collection");
        collection.setDescription("Public collection description");
        collection.setVisible(true);

        CollectionDto publicCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //create private collection
        collection = new CollectionCreationDto();
        collection.setTitle("Private collection");
        collection.setDescription("Private collection description");
        collection.setVisible(false);

        CollectionDto privateCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //create private collection owned by another user
        collection = new CollectionCreationDto();
        collection.setTitle("Moderator's Private collection");
        collection.setDescription("Moderator's Private collection description");
        collection.setVisible(false);

        CollectionDto moderatorsPrivateCollection = createCollection(collection, MODERATOR_JWT);

        //then
        mvc.perform(get("/api/collection-search?q=*")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("collections", Matchers.hasSize(1)))
                .andExpect(jsonPath("collections[0].title", is("Public collection")))
                .andExpect(jsonPath("collections[0].description", is("Public collection description")));

        //cleanup
        removeCollection(publicCollection.getId(), CONTRIBUTOR_JWT);
        removeCollection(privateCollection.getId(), CONTRIBUTOR_JWT);
        removeCollection(moderatorsPrivateCollection.getId(), MODERATOR_JWT);

    }

    @Test
    void shouldReturnCollectionSearchDatesInStandardApiFormat() throws Exception {

        //given - a collection with a title unique enough to find via search
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Datesearchrepro collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        // the collection endpoint itself always served the standard format so these
        // assertions should pass, but we check them anyway to be sure
        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("createdAt", hasDateFormat(ApiDateTimeFormatter.outputDateTimePattern)))
                .andExpect(jsonPath("updatedAt", hasDateFormat(ApiDateTimeFormatter.outputDateTimePattern)));

        //when / then - the search must serve the same format. previously returned
        // e.g. 2026-12-02T06:39:21.551+00:00 (millis + colon offset), so both
        // assertions below failed
        mvc.perform(get("/api/collection-search")
                        .param("q", "Datesearchrepro")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$..title", Matchers.hasItem(is("Datesearchrepro collection"))))
                .andExpect(jsonPath("$..createdAt", Matchers.everyItem(hasDateFormat(ApiDateTimeFormatter.outputDateTimePattern))))
                .andExpect(jsonPath("$..updatedAt", Matchers.everyItem(hasDateFormat(ApiDateTimeFormatter.outputDateTimePattern))));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldRebuildTheCollectionsIndex() throws Exception {

        //given - two collections, indexed as a side effect of being created
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Reindexable collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        CollectionCreationDto secondCollection = new CollectionCreationDto();
        secondCollection.setTitle("Second reindexable collection");
        secondCollection.setDescription("Simple collection description");
        secondCollection.setVisible(true);

        CollectionDto createdSecondCollection = createCollection(secondCollection, CONTRIBUTOR_JWT);

        // and - an empty index, simulating a new/lost Solr core
        solrClient.deleteByQuery("marketplace-collections", "*:*");
        solrClient.commit("marketplace-collections");

        // the search finds nothing while the index is empty
        mvc.perform(get("/api/collection-search")
                        .param("q", "Reindexable")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("hits", is(0)));

        //when - the index is rebuilt from the database
        mvc.perform(put("/api/collection-reindex")
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk());

        //then - the collections are searchable again
        mvc.perform(get("/api/collection-search")
                        .param("q", "Reindexable")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$..title", Matchers.hasItems(
                        is("Reindexable collection"), is("Second reindexable collection"))));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
        removeCollection(createdSecondCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldNotReturnPrivateCollectionsInSearchResults() throws Exception {

        //given - a public and a private collection owned by the same user
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Searchable public collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        CollectionCreationDto privateCollection = new CollectionCreationDto();
        privateCollection.setTitle("Searchable private collection");
        privateCollection.setDescription("Simple collection description");
        privateCollection.setVisible(false);

        CollectionDto createdPrivateCollection = createCollection(privateCollection, CONTRIBUTOR_JWT);

        // the private collection must not be in the index at all - not just filtered
        // out of the query
        SolrDocument privateDoc = solrClient.getById(
                "marketplace-collections", createdPrivateCollection.getId().toString());
        assertNull(privateDoc, "a private collection was indexed");

        //when / then - searching as the owner, the private collection must still
        // not appear: collection-search backs the public collections page, so it
        // returns public collections only (currently the owner's private
        // collections are included)
        mvc.perform(get("/api/collection-search")
                        .param("q", "Searchable")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$..title", Matchers.hasItem(is("Searchable public collection"))))
                .andExpect(jsonPath("$..title", Matchers.not(Matchers.hasItem(is("Searchable private collection")))));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
        removeCollection(createdPrivateCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldRemoveCollectionFromSearchWhenMadePrivate() throws Exception {

        //given - a public collection that appears in search, even to its owner
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Soon private collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        mvc.perform(get("/api/collection-search")
                        .param("q", "Soon private")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$..title", Matchers.hasItem(is("Soon private collection"))));

        //when - the owner makes it private
        collection.setVisible(false);
        String modifiedPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(collection);

        mvc.perform(put("/api/collections/{id}", createdCollection.getId())
                        .content(modifiedPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk());

        //then - it disappears from the owner's search results too
        mvc.perform(get("/api/collection-search")
                        .param("q", "Soon private")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$..title", Matchers.not(Matchers.hasItem(is("Soon private collection")))));

        // and - making it public again puts it back
        collection.setVisible(true);
        modifiedPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(collection);

        mvc.perform(put("/api/collections/{id}", createdCollection.getId())
                        .content(modifiedPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk());

        mvc.perform(get("/api/collection-search")
                        .param("q", "Soon private")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$..title", Matchers.hasItem(is("Soon private collection"))));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldReturnRecommendedFlagInSearchResults() throws Exception {

        //given - a public collection, recommended after creation
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Recommendable collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        recommendCollection(createdCollection.getId(), true, MODERATOR_JWT);

        // and - the indexed document itself carries both flags, updated by the
        // recommend endpoint without any reindex
        SolrDocument document = solrClient.getById(
                "marketplace-collections", createdCollection.getId().toString());
        assertEquals(true, document.getFieldValue("recommended"));
        assertEquals(true, document.getFieldValue("visible"));

        //when / then - the search returns the flags
        mvc.perform(get("/api/collection-search")
                        .param("q", "Recommendable")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("collections", Matchers.hasSize(1)))
                .andExpect(jsonPath("collections[0].id", is(createdCollection.getId().intValue())))
                .andExpect(jsonPath("collections[0].recommended", is(true)))
                .andExpect(jsonPath("collections[0].visible", is(true)));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldReturnFalseRecommendedFlagForNonRecommendedCollection() throws Exception {

        //given - a public collection that is never recommended (indexed on creation)
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Unrecommended collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //when / then - the search reports the flag as false, the collection as visible
        mvc.perform(get("/api/collection-search")
                        .param("q", "Unrecommended")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("collections", Matchers.hasSize(1)))
                .andExpect(jsonPath("collections[0].id", is(createdCollection.getId().intValue())))
                .andExpect(jsonPath("collections[0].recommended", is(false)))
                .andExpect(jsonPath("collections[0].visible", is(true)));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldFilterOnlyRecommendedCollectionsInSearch() throws Exception {

        //given - a recommended and a non-recommended public collection sharing a search token
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Filterable recommended collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto recommendedCollection = createCollection(collection, CONTRIBUTOR_JWT);

        CollectionCreationDto secondCollection = new CollectionCreationDto();
        secondCollection.setTitle("Filterable plain collection");
        secondCollection.setDescription("Simple collection description");
        secondCollection.setVisible(true);

        CollectionDto plainCollection = createCollection(secondCollection, CONTRIBUTOR_JWT);

        recommendCollection(recommendedCollection.getId(), true, MODERATOR_JWT);

        //when / then - without the filter both collections are returned
        mvc.perform(get("/api/collection-search")
                        .param("q", "Filterable")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$..title", Matchers.hasItems(
                        is("Filterable recommended collection"), is("Filterable plain collection"))));

        // and - recommended=true leaves only the recommended one
        mvc.perform(get("/api/collection-search")
                        .param("q", "Filterable")
                        .param("recommended", "true")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$..title", Matchers.hasItem(is("Filterable recommended collection"))))
                .andExpect(jsonPath("$..title", Matchers.not(Matchers.hasItem(is("Filterable plain collection")))));

        //cleanup
        removeCollection(recommendedCollection.getId(), CONTRIBUTOR_JWT);
        removeCollection(plainCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldReturnAllCollectionsWhenRecommendedFlagIsFalse() throws Exception {

        //given - a recommended and a non-recommended public collection sharing a search token
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Includable recommended collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto recommendedCollection = createCollection(collection, CONTRIBUTOR_JWT);

        CollectionCreationDto secondCollection = new CollectionCreationDto();
        secondCollection.setTitle("Includable plain collection");
        secondCollection.setDescription("Simple collection description");
        secondCollection.setVisible(true);

        CollectionDto plainCollection = createCollection(secondCollection, CONTRIBUTOR_JWT);

        recommendCollection(recommendedCollection.getId(), true, MODERATOR_JWT);

        //when / then - recommended=false must not restrict the results: both
        // collections come back, with their flags
        mvc.perform(get("/api/collection-search")
                        .param("q", "Includable")
                        .param("recommended", "false")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$..title", Matchers.hasItems(
                        is("Includable recommended collection"), is("Includable plain collection"))))
                .andExpect(jsonPath("$..recommended", Matchers.hasItems(is(true), is(false))));

        //cleanup
        removeCollection(recommendedCollection.getId(), CONTRIBUTOR_JWT);
        removeCollection(plainCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldUpdateSearchIndexWhenRecommendedFlagIsFlipped() throws Exception {

        //given - a public collection that is not recommended
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Flaggable collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //when - the collection is recommended
        recommendCollection(createdCollection.getId(), true, MODERATOR_JWT);

        //then - the search reflects the flag without any reindex
        mvc.perform(get("/api/collection-search")
                        .param("q", "Flaggable")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("collections", Matchers.hasSize(1)))
                .andExpect(jsonPath("collections[0].recommended", is(true)));

        //when - the flag is removed again
        recommendCollection(createdCollection.getId(), false, MODERATOR_JWT);

        //then - the search reflects that too, as does the indexed document
        mvc.perform(get("/api/collection-search")
                        .param("q", "Flaggable")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("collections", Matchers.hasSize(1)))
                .andExpect(jsonPath("collections[0].recommended", is(false)));

        SolrDocument document = solrClient.getById(
                "marketplace-collections", createdCollection.getId().toString());
        assertEquals(false, document.getFieldValue("recommended"));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    private void recommendCollection(Long collectionId, boolean recommended, String jwt) throws Exception {
        mvc.perform(put("/api/collections/{id}/recommended", collectionId)
                        .content("{\"recommended\": " + recommended + "}")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", jwt))
                .andExpect(status().isOk());
    }

    @Test
    void shouldReturnOwnerInCollectionSearchResults() throws Exception {

        //given - a collection owned by the contributor
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Owner searchable collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //then - the search result names the owner, without account details
        mvc.perform(get("/api/collection-search")
                        .param("q", "Owner searchable")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("collections[0].owner.username", is("Contributor")))
                .andExpect(jsonPath("collections[0].owner.id").exists())
                .andExpect(jsonPath("collections[0].owner.email").doesNotExist());

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }
}
