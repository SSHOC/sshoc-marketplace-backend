package eu.sshopencloud.marketplace.controllers.collections;

import com.fasterxml.jackson.databind.ObjectMapper;
import eu.sshopencloud.marketplace.conf.TestJsonMapper;
import eu.sshopencloud.marketplace.conf.auth.LogInTestClient;
import eu.sshopencloud.marketplace.conf.datetime.ApiDateTimeFormatter;
import eu.sshopencloud.marketplace.dto.collections.CollectionCreationDto;
import eu.sshopencloud.marketplace.dto.collections.CollectionDto;
import eu.sshopencloud.marketplace.dto.collections.CollectionItemCreationDto;
import eu.sshopencloud.marketplace.dto.collections.CollectionRecommendedDto;
import eu.sshopencloud.marketplace.dto.collections.CollectionSuggestionCreationDto;
import eu.sshopencloud.marketplace.dto.collections.CollectionSuggestionStatusActionDto;
import eu.sshopencloud.marketplace.dto.actors.ActorId;
import eu.sshopencloud.marketplace.dto.actors.ActorRoleId;
import eu.sshopencloud.marketplace.dto.collections.CollectionCreationContributorDto;
import eu.sshopencloud.marketplace.model.search.IndexCollection;
import eu.sshopencloud.marketplace.util.MediaTestUploadUtils;
import eu.sshopencloud.marketplace.dto.items.ItemMediaCore;
import eu.sshopencloud.marketplace.dto.items.MediaDetailsId;
import eu.sshopencloud.marketplace.dto.tools.ToolCore;
import eu.sshopencloud.marketplace.dto.tools.ToolDto;
import eu.sshopencloud.marketplace.dto.vocabularies.ConceptId;
import eu.sshopencloud.marketplace.dto.vocabularies.VocabularyId;
import eu.sshopencloud.marketplace.model.collections.Collection;
import eu.sshopencloud.marketplace.model.search.IndexItem;
import lombok.extern.slf4j.Slf4j;
import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.SolrQuery;
import org.apache.solr.client.solrj.SolrRequest;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;


import static org.hamcrest.Matchers.*;
import static eu.sshopencloud.marketplace.conf.datetime.DateFormatMatcher.hasDateFormat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;

@SpringBootTest
@DirtiesContext
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.MethodName.class)
@Slf4j
@Transactional
class CollectionControllerITCase extends CollectionControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    private static String CONTRIBUTOR_JWT;
    private static String IMPORTER_JWT;
    private static String MODERATOR_JWT;
    private static String ADMINISTRATOR_JWT;
    @Autowired
    private SolrClient solrClient;

    @Autowired
    private EntityManager entityManager;


    @BeforeEach
    void init() throws Exception {
        CONTRIBUTOR_JWT = LogInTestClient.getJwt(mvc, "Contributor", "q1w2e3r4t5");
        IMPORTER_JWT = LogInTestClient.getJwt(mvc, "System importer", "q1w2e3r4t5");
        MODERATOR_JWT = LogInTestClient.getJwt(mvc, "Moderator", "q1w2e3r4t5");
        ADMINISTRATOR_JWT = LogInTestClient.getJwt(mvc, "Administrator", "q1w2e3r4t5");
    }

    @Test
    void shouldReturnEmptyCollectionsList() throws Exception {

        mvc.perform(get("/api/collections")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("collections", Matchers.hasSize(0)));
    }

    @Test
    void shouldReturnAllPublicCollections() throws Exception {

        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //then
        mvc.perform(get("/api/collections")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("collections", Matchers.hasSize(1)))
                .andExpect(jsonPath("collections[0].title", is("Simple collection")))
                .andExpect(jsonPath("collections[0].description", is("Simple collection description")))
                .andExpect(jsonPath("collections[0].visible", is(Boolean.valueOf("true"))))
                .andExpect(jsonPath("collections[0].collectionItems").doesNotExist());

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldReturnEmptyCollectionsListEvenThoughThereAreSomePrivateCollections() throws Exception {

        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(false);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //then
        mvc.perform(get("/api/collections")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("collections", Matchers.hasSize(0)));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldReturnEmptyPrivateCollectionsForNonAuthenticatedUser() throws Exception {

        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //then
        mvc.perform(get("/api/collections?readMode=PRIVATE")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("collections", Matchers.hasSize(0)));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldReturnOnlyPrivateCollectionsForAuthenticatedUser() throws Exception {

        //given
        CollectionCreationDto publicCollection = new CollectionCreationDto();
        publicCollection.setTitle("Simple collection");
        publicCollection.setDescription("Simple collection description");
        publicCollection.setVisible(true);

        CollectionDto createdPublicCollection = createCollection(publicCollection, CONTRIBUTOR_JWT);


        CollectionCreationDto privateCollection = new CollectionCreationDto();
        privateCollection.setTitle("Simple private collection");
        privateCollection.setDescription("Simple private collection description");
        privateCollection.setVisible(false);

        CollectionDto createdPrivateCollection = createCollection(privateCollection, CONTRIBUTOR_JWT);
        //then
        mvc.perform(get("/api/collections?readMode=PRIVATE")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("collections", Matchers.hasSize(1)))
                .andExpect(jsonPath("collections[0].title", Matchers.is("Simple private collection")));

        //cleanup
        removeCollection(createdPrivateCollection.getId(), CONTRIBUTOR_JWT);
        removeCollection(createdPublicCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldReturnAllCollectionsOwnedByAuthenticatedUser() throws Exception {

        //given
        CollectionCreationDto userPrivateCollection = new CollectionCreationDto();
        userPrivateCollection.setTitle("Simple collection");
        userPrivateCollection.setDescription("Simple collection description");
        userPrivateCollection.setVisible(true);

        CollectionDto createdPrivateCollection = createCollection(userPrivateCollection, CONTRIBUTOR_JWT);


        CollectionCreationDto userPublicCollection = new CollectionCreationDto();
        userPublicCollection.setTitle("Simple public collection");
        userPublicCollection.setDescription("Simple public collection description");
        userPublicCollection.setVisible(false);

        CollectionDto createdPublicCollection = createCollection(userPublicCollection, CONTRIBUTOR_JWT);
        //then
        mvc.perform(get("/api/collections?readMode=OWNED_BY_CALLER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("collections", Matchers.hasSize(2)))
                .andExpect(jsonPath("collections[*].title", hasItems("Simple public collection", "Simple collection")))
                .andExpect(jsonPath("collections[*].description", hasItems("Simple collection description", "Simple public collection description")));

        //cleanup
        removeCollection(createdPrivateCollection.getId(), CONTRIBUTOR_JWT);
        removeCollection(createdPublicCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldNotAllowToCreateCollectionForNonAuthenticatedUser() throws Exception {
        mvc.perform(post("/api/collections")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldCreateCollectionWithoutItems() throws Exception {

        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        String payload = TestJsonMapper.serializingObjectMapper().writeValueAsString(collection);

        //then
        String cratedCollection = mvc.perform(post("/api/collections")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("title", is("Simple collection")))
                .andExpect(jsonPath("description", is("Simple collection description")))
                .andExpect(jsonPath("visible", is(Boolean.valueOf("true"))))
                .andExpect(jsonPath("collectionItems.items", Matchers.hasSize(0)))
                .andExpect(jsonPath("collectionItems.items", Matchers.hasSize(0)))
                .andExpect(jsonPath("recommended", is(Boolean.valueOf("false"))))
                .andReturn().getResponse().getContentAsString();

        //cleanup
        CollectionDto createdCollection = mapper.readValue(cratedCollection, CollectionDto.class);
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldNotAllowToCreateCollectionWithNonExistingItems() throws Exception {
        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setContainedItems(List.of("abc","abc"));
        collection.setVisible(true);

        String payload = TestJsonMapper.serializingObjectMapper().writeValueAsString(collection);

        mvc.perform(post("/api/collections")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldCreateCollectionWithItems() throws Exception {
        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setContainedItems(List.of("vHQEhe", "WfcKvG"));
        collection.setVisible(true);

        String payload = TestJsonMapper.serializingObjectMapper().writeValueAsString(collection);

        //then
        String cratedCollection = mvc.perform(post("/api/collections")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("title", is("Simple collection")))
                .andExpect(jsonPath("description", is("Simple collection description")))
                .andExpect(jsonPath("visible", is(Boolean.valueOf("true"))))
                .andExpect(jsonPath("collectionItems.items", Matchers.hasSize(2)))
                .andExpect(jsonPath("collectionItems.items[0].persistentId", is("vHQEhe")))
                .andExpect(jsonPath("collectionItems.items[0].category", is("workflow")))
                .andExpect(jsonPath("collectionItems.items[1].persistentId", is("WfcKvG")))
                .andExpect(jsonPath("collectionItems.items[1].category", is("training-material")))
                .andReturn().getResponse().getContentAsString();

        //cleanup
        CollectionDto createdCollection = mapper.readValue(cratedCollection, CollectionDto.class);
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldReadCreatedCollection() throws Exception {
        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //then
        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("title", is("Simple collection")))
                .andExpect(jsonPath("description", is("Simple collection description")))
                .andExpect(jsonPath("visible", is(Boolean.valueOf("true"))));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldModifyExistingCollection() throws Exception {

        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //when
        collection.setTitle("Modified collection title");
        String modifiedPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(collection);

        mvc.perform(put("/api/collections/{id}", createdCollection.getId())
                        .content(modifiedPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("title", is("Modified collection title")))
                .andExpect(jsonPath("description", is("Simple collection description")))
                .andExpect(jsonPath("visible", is(Boolean.valueOf("true"))))
                .andReturn().getResponse().getContentAsString();

        // Flush the SQL and clear the persistence context so that
        // we can read the updated entity from the database in the next GET request.
        // This is important because without it we simply get the in-memory cached
        // version and don't actually hit the DB so any key constraints etc. won't
        // have been applied yet so won't have triggered exceptions
        entityManager.flush();
        entityManager.clear();

        //then
        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("title", is("Modified collection title")))
                .andExpect(jsonPath("description", is("Simple collection description")))
                .andExpect(jsonPath("visible", is(Boolean.valueOf("true"))));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldNotAllowToModifyExistingCollectionCreatedByAnotherUser() throws Exception {

        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //when
        collection.setTitle("Modified collection title");
        String modifiedPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(collection);

        //then
        mvc.perform(put("/api/collections/{id}", createdCollection.getId())
                        .content(modifiedPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", IMPORTER_JWT))
                .andExpect(status().isForbidden())
                .andReturn().getResponse().getContentAsString();

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldNotAllowToNullifyTitle() throws Exception {

        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //when
        collection.setTitle(null);
        String modifiedPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(collection);

        //then
        mvc.perform(put("/api/collections/{id}", createdCollection.getId())
                        .content(modifiedPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("errors[0].field", is("title")))
                .andExpect(jsonPath("errors[0].code", is("field.required")))
                .andExpect(jsonPath("errors[0].message", is("Title is required")));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldNotAllowToNullifyDescription() throws Exception {

        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //when
        collection.setDescription(null);
        String modifiedPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(collection);

        //then
        mvc.perform(put("/api/collections/{id}", createdCollection.getId())
                        .content(modifiedPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("errors[0].field", is("description")))
                .andExpect(jsonPath("errors[0].code", is("field.required")))
                .andExpect(jsonPath("errors[0].message", is("Description is required")));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldGetAndDeleteCollectionWithThumbnailAndContributor() throws Exception {
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        // upload a media file to get a valid mediaId
        UUID seriouscatId = MediaTestUploadUtils.uploadMedia(mvc, mapper, "seriouscat.jpg", CONTRIBUTOR_JWT);

        // Create a thumbnail using the valid mediaId
        ItemMediaCore thumbnail = new ItemMediaCore();
        thumbnail.setInfo(new MediaDetailsId(seriouscatId));

        // use the same concept as in the VocabularyControllerITCase test, so that we know the concept exists in the database
        thumbnail.setConcept(new ConceptId("Qhull", new VocabularyId("software-license"), null));
        collection.setThumbnail(thumbnail);

        CollectionCreationContributorDto initialC1 = new CollectionCreationContributorDto();
        initialC1.setActor(new ActorId(2L));
        initialC1.setRole(new ActorRoleId("author"));
        collection.getContributors().add(initialC1);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);


         // Flush and clear the persistence context so that the GET below loads the
        // collection fresh from the database. Without this, findById hits the
        // first-level cache and returns the same in-memory entity the POST response
        // was built from, so the bug is never exercised.
        entityManager.flush();
        entityManager.clear();
        
        //when / then - loading the collection from the database must not blow up.
        // Before the fix this returns 500 Handler dispatch failed: StackOverflowError
        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("title", is("Simple collection")))
                .andExpect(jsonPath("thumbnail.mediaId", is(seriouscatId.toString())));

        entityManager.flush();
        entityManager.clear();

        // and - deletion must work too; this also cleans the collection up
        mvc.perform(delete("/api/collections/{id}", createdCollection.getId())
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldNotDeleteActorThatIsReferencedAsCollectionContributor() throws Exception {

        //given - a dedicated actor, so shared test data is left alone
        String actorPayload = """
                {
                    "name": "Collection contributor deletion test",
                    "externalIds": [],
                    "affiliations": []
                }
                """;

        String actorResponse = mvc.perform(post("/api/actors")
                        .content(actorPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", MODERATOR_JWT))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        long actorId = mapper.readTree(actorResponse).get("id").asLong();

        // and - a collection on which the actor is a contributor
        // (no thumbnail needed - contributor-only collections load and delete fine)
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Collection referencing deletable actor");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionCreationContributorDto contributor = new CollectionCreationContributorDto();
        contributor.setActor(new ActorId(actorId));
        contributor.setRole(new ActorRoleId("author"));
        collection.getContributors().add(contributor);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        // sanity check - the contributor must actually be on the collection,
        // otherwise everything after this proves nothing
        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("contributors[0].actor.name",
                        is("Collection contributor deletion test")));

        //when / then - deleting a referenced actor must fail with a meaningful
        // conflict, not a 500 FK violation. NOT_SUPPORTED suspends the test
        // transaction so each request commits, like a real deployment - otherwise
        // the delete SQL is deferred and the request misleadingly returns 200.
        mvc.perform(delete("/api/actors/{id}", actorId)
                        .header("Authorization", MODERATOR_JWT))
                .andExpect(status().isBadRequest());

        // and - once the collection is gone, the actor is deletable again
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);

        mvc.perform(delete("/api/actors/{id}", actorId)
                        .header("Authorization", MODERATOR_JWT))
                .andExpect(status().isOk());
    }

    @Test
    void shouldAllowUpdateToAddThumbnail() throws Exception {

        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //when
        
        // upload a media file to get a valid mediaId
        UUID seriouscatId = MediaTestUploadUtils.uploadMedia(mvc, mapper, "seriouscat.jpg", CONTRIBUTOR_JWT);

        // Create a thumbnail using the valid mediaId
        ItemMediaCore thumbnail = new ItemMediaCore();
        thumbnail.setInfo(new MediaDetailsId(seriouscatId));

        // use the same concept as in the VocabularyControllerITCase test, so that we know the concept exists in the database
        thumbnail.setConcept(new ConceptId("Qhull", new VocabularyId("software-license"), null));
        collection.setThumbnail(thumbnail);

        String modifiedPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(collection);

        // we check that the values are as expected in the PUT response, but as the thumbnail
        // isn't part of the response we can't check it here, so we check it in the GET response below
        mvc.perform(put("/api/collections/{id}", createdCollection.getId())
                        .content(modifiedPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("title", is("Simple collection")))
                .andExpect(jsonPath("description", is("Simple collection description")))
                .andExpect(jsonPath("visible", is(Boolean.valueOf("true"))));

        // Flush the SQL and clear the persistence context so that
        // we can read the updated entity from the database in the next GET request.
        // This is important because without it we simply get the in-memory cached
        // version and don't actually hit the DB so any key constraints etc. won't
        // have been applied yet so won't have triggered exceptions
        entityManager.flush();
        entityManager.clear();

        //then
        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("title", is("Simple collection")))
                .andExpect(jsonPath("description", is("Simple collection description")))
                .andExpect(jsonPath("visible", is(Boolean.valueOf("true"))))
                .andExpect(jsonPath("thumbnail.mediaId", is(seriouscatId.toString())))
                .andExpect(jsonPath("thumbnail.concept.code", is("Qhull")))
                .andExpect(jsonPath("thumbnail.concept.vocabulary.code", is("software-license")));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldAllowUpdateToShuffleContributorOrder() throws Exception {
        // given - Step 1: Create a brand new, clean payload for initial collection generation
        CollectionCreationDto creationDto = new CollectionCreationDto();
        creationDto.setTitle("Contributor Reordering Test");
        creationDto.setDescription("Testing that shuffling composite key entities does not cause Hibernate clashes");
        creationDto.setVisible(true);

        // First Contributor: Actor 2 as Author
        CollectionCreationContributorDto initialC1 = new CollectionCreationContributorDto();
        initialC1.setActor(new ActorId(2L));
        initialC1.setRole(new ActorRoleId("author"));
        creationDto.getContributors().add(initialC1);        

        // Second Contributor: Actor 1 as Contributor
        CollectionCreationContributorDto initialC2 = new CollectionCreationContributorDto();
        initialC2.setActor(new ActorId(1L));
        initialC2.setRole(new ActorRoleId("contributor"));
        creationDto.getContributors().add(initialC2);


        // create the collection with the initial contributor order: [Actor 2 as Author, Actor 1 as Contributor]
        CollectionDto createdCollectionDto = createCollection(creationDto, CONTRIBUTOR_JWT);

        // Verify initial state order holds as expected
        mvc.perform(get("/api/collections/{id}", createdCollectionDto.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("contributors[0].role.code", is("author")))
                .andExpect(jsonPath("contributors[1].role.code", is("contributor")));


        creationDto.getContributors().clear(); // Clear the initial contributors list to prepare for update

        // put them in the list in the reverse order
        creationDto.getContributors().add(initialC2); // Actor 1 as Contributor
        creationDto.getContributors().add(initialC1); // Actor 2 as Author

        String modifiedPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(creationDto);

        // then - Perform the PUT update request and check the updated order
        mvc.perform(put("/api/collections/{id}", createdCollectionDto.getId())
                        .content(modifiedPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("contributors", hasSize(2)))
                .andExpect(jsonPath("contributors[0].role.code", is("contributor")))
                .andExpect(jsonPath("contributors[1].role.code", is("author")));

        // Flush the SQL and clear the persistence context so that
        // we can read the updated entity from the database in the next GET request.
        // This is important because without it we simply get the in-memory cached
        // version and don't actually hit the DB so any key constraints etc. won't
        // have been applied yet so won't have triggered exceptions
        entityManager.flush();
        entityManager.clear();

        // Verify persistence holds the shuffled sequence using a GET query
        mvc.perform(get("/api/collections/{id}", createdCollectionDto.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("contributors", hasSize(2)))
                .andExpect(jsonPath("contributors[0].role.code", is("contributor")))
                .andExpect(jsonPath("contributors[1].role.code", is("author")));

        // cleanup
        removeCollection(createdCollectionDto.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldAllowUpdateToChangeThumbnail() throws Exception {

        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        //when
        
        // upload a media file to get a valid mediaId
        UUID seriouscatId = MediaTestUploadUtils.uploadMedia(mvc, mapper, "seriouscat.jpg", CONTRIBUTOR_JWT);
        // Create a thumbnail using the valid mediaId
        ItemMediaCore thumbnail = new ItemMediaCore();
        thumbnail.setInfo(new MediaDetailsId(seriouscatId));
        thumbnail.setCaption("Serious Cat");
        collection.setThumbnail(thumbnail);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("title", is("Simple collection")))
                .andExpect(jsonPath("description", is("Simple collection description")))
                .andExpect(jsonPath("visible", is(Boolean.valueOf("true"))))
                .andExpect(jsonPath("thumbnail.mediaId", is(seriouscatId.toString())));

        UUID grumpcatId = MediaTestUploadUtils.uploadMedia(mvc, mapper, "grumpycat.png", CONTRIBUTOR_JWT);

        ItemMediaCore updatedThumbnail = new ItemMediaCore();
        updatedThumbnail.setInfo(new MediaDetailsId(grumpcatId));
        updatedThumbnail.setCaption("Grumpy Cat");
        collection.setThumbnail(updatedThumbnail);

        String modifiedPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(collection);

        // we check that the values are as expected in the PUT response, but as the thumbnail
        // isn't part of the response we can't check it here, so we check it in the GET response below
        mvc.perform(put("/api/collections/{id}", createdCollection.getId())
                        .content(modifiedPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("title", is("Simple collection")))
                .andExpect(jsonPath("description", is("Simple collection description")))
                .andExpect(jsonPath("visible", is(Boolean.valueOf("true"))));

        // Flush the SQL and clear the persistence context so that
        // we can read the updated entity from the database in the next GET request.
        // This is important because without it we simply get the in-memory cached
        // version and don't actually hit the DB so any key constraints etc. won't
        // have been applied yet so won't have triggered exceptions
        entityManager.flush();
        entityManager.clear();

        //then
        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("title", is("Simple collection")))
                .andExpect(jsonPath("description", is("Simple collection description")))
                .andExpect(jsonPath("visible", is(Boolean.valueOf("true"))))
                .andExpect(jsonPath("thumbnail.mediaId", is(grumpcatId.toString())));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldAllowUpdateToRemoveThumbnail() throws Exception {

        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        //when
        
        // upload a media file to get a valid mediaId
        UUID seriouscatId = MediaTestUploadUtils.uploadMedia(mvc, mapper, "seriouscat.jpg", CONTRIBUTOR_JWT);
        // Create a thumbnail using the valid mediaId
        ItemMediaCore thumbnail = new ItemMediaCore();
        thumbnail.setInfo(new MediaDetailsId(seriouscatId));
        thumbnail.setCaption("Serious Cat");
        collection.setThumbnail(thumbnail);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        // we need to flush here so that the thumbnail is created otherwise
        // when we flush after removing it we get an error because hibernate
        // handles orphan removals before inserts which in this case means trying
        // to remove the thumbnail before we've had a chance to actually add it.
        // (this can only happen in the test — in production the POST and PUT are
        // separate transactions, so the thumbnail row always exists by the time
        // a removal happens)
        entityManager.flush();
        entityManager.clear();

        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("title", is("Simple collection")))
                .andExpect(jsonPath("description", is("Simple collection description")))
                .andExpect(jsonPath("visible", is(Boolean.valueOf("true"))))
                .andExpect(jsonPath("thumbnail.mediaId", is(seriouscatId.toString())));

        collection.setThumbnail(null); //remove thumbnail

        String modifiedPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(collection);

        // we check that the values are as expected in the PUT response, but as the thumbnail
        // isn't part of the response we can't check it here, so we check it in the GET response below
        mvc.perform(put("/api/collections/{id}", createdCollection.getId())
                        .content(modifiedPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("title", is("Simple collection")))
                .andExpect(jsonPath("description", is("Simple collection description")))
                .andExpect(jsonPath("visible", is(Boolean.valueOf("true"))));

        entityManager.flush();
        entityManager.clear();

        // we want to check that the thumbnail has actually been removed from the DB
        // with the orphanRemoval=true property. We do this by explicitly checking
        // that there are no CollectionThumbnails present for this collection we created
        Long count = entityManager.createQuery(
                "select count(t) from CollectionThumbnail t where t.collection.id = :id", Long.class)
                        .setParameter("id", createdCollection.getId())
                        .getSingleResult();
        assertEquals(0, count, "thumbnail row should have been deleted by orphan removal");

        // then double check that the GET works properly now that the thumbnail has
        // gone and that there is no thumbnail in the response
        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("title", is("Simple collection")))
                .andExpect(jsonPath("description", is("Simple collection description")))
                .andExpect(jsonPath("visible", is(Boolean.valueOf("true"))))
                .andExpect(jsonPath("thumbnail").doesNotExist());

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldAllowUpdateToSetContributors() throws Exception {

        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        CollectionCreationContributorDto  contributor = new CollectionCreationContributorDto();
        contributor.setActor(new ActorId(1L));
        contributor.setRole(new ActorRoleId("funder"));
        collection.getContributors().add(contributor);

        String modifiedPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(collection);

        mvc.perform(put("/api/collections/{id}", createdCollection.getId())
                        .content(modifiedPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("title", is("Simple collection")))
                .andExpect(jsonPath("description", is("Simple collection description")))
                .andExpect(jsonPath("visible", is(Boolean.valueOf("true"))))
                .andExpect(jsonPath("contributors[0].role.code", is("funder")))
                .andExpect(jsonPath("contributors[0].role.label", is("Funder")))
                .andExpect(jsonPath("contributors[0].actor.id", is(1)));

        // Flush the SQL and clear the persistence context so that
        // we can read the updated entity from the database in the next GET request.
        // This is important because without it we simply get the in-memory cached
        // version and don't actually hit the DB so any key constraints etc. won't
        // have been applied yet so won't have triggered exceptions
        entityManager.flush();
        entityManager.clear();

        //then
        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("title", is("Simple collection")))
                .andExpect(jsonPath("description", is("Simple collection description")))
                .andExpect(jsonPath("visible", is(Boolean.valueOf("true"))))
                .andExpect(jsonPath("contributors[0].role.code", is("funder")))
                .andExpect(jsonPath("contributors[0].role.label", is("Funder")))
                .andExpect(jsonPath("contributors[0].actor.id", is(1)));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldAllowToModifyExistingCollectionCreatedByAnotherUserByModerator() throws Exception {

        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //when
        collection.setTitle("Modified collection title");
        String modifiedPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(collection);

        mvc.perform(put("/api/collections/{id}", createdCollection.getId())
                        .content(modifiedPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", MODERATOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("title", is("Modified collection title")))
                .andExpect(jsonPath("description", is("Simple collection description")))
                .andExpect(jsonPath("visible", is(Boolean.valueOf("true"))))
                .andReturn().getResponse().getContentAsString();

        entityManager.flush();
        entityManager.clear();

        //then
        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("title", is("Modified collection title")))
                .andExpect(jsonPath("description", is("Simple collection description")))
                .andExpect(jsonPath("visible", is(Boolean.valueOf("true"))));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldReindexExistingCollectionDuringCollectionModification() throws Exception {

        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //when
        collection.setTitle("Modified collection title");
        collection.setDescription("Modified collection description");
        String modifiedPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(collection);

        mvc.perform(put("/api/collections/{id}", createdCollection.getId())
                        .content(modifiedPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("title", is("Modified collection title")))
                .andExpect(jsonPath("description", is("Modified collection description")))
                .andExpect(jsonPath("visible", is(Boolean.valueOf("true"))))
                .andReturn().getResponse().getContentAsString();

        //then
        SolrQuery solrQuery = new SolrQuery("id:\"" + createdCollection.getId()+"\"");

        QueryResponse results = solrClient.query(IndexCollection.COLLECTION_NAME, solrQuery, SolrRequest.METHOD.POST);


        MatcherAssert.assertThat(results.getResults(), Matchers.hasSize(1));
        MatcherAssert.assertThat(results.getResults().getFirst().get(IndexCollection.ID_FIELD), Matchers.is(String.valueOf(createdCollection.getId())));
        MatcherAssert.assertThat(results.getResults().getFirst().get(IndexCollection.TITLE_FIELD), Matchers.is("Modified collection title"));
        MatcherAssert.assertThat(results.getResults().getFirst().get(IndexCollection.DESCRIPTION_FIELD), Matchers.is("Modified collection description"));
        MatcherAssert.assertThat(results.getResults().getFirst().get(IndexCollection.VISIBLE_FIELD), Matchers.is(Boolean.valueOf("true")));


        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldRemoveIndexedCollectionFromSolrDuringCollectionRemoval() throws Exception {

        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //when
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);

        //then
        SolrQuery solrQuery = new SolrQuery("id:\"" + createdCollection.getId()+"\"");
        QueryResponse results = solrClient.query(IndexCollection.COLLECTION_NAME, solrQuery, SolrRequest.METHOD.POST);

        MatcherAssert.assertThat(results.getResults(), Matchers.hasSize(0));
    }

    @Test
    void shouldRemoveCollection() throws Exception {
        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //when
        mvc.perform(delete("/api/collections/{collectionId}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk());

        entityManager.flush();
        entityManager.clear();

        //then
        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldConvertCollectionFromPrivateToPublic() throws Exception {

        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(false);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //when
        collection.setVisible(true);
        String modifiedPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(collection);

        mvc.perform(put("/api/collections/{id}", createdCollection.getId())
                        .content(modifiedPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("title", is("Simple collection")))
                .andExpect(jsonPath("description", is("Simple collection description")))
                .andExpect(jsonPath("visible", is(Boolean.valueOf("true"))))
                .andReturn().getResponse().getContentAsString();

        // Flush the SQL and clear the persistence context so that
        // we can read the updated entity from the database in the next GET request.
        // This is important because without it we simply get the in-memory cached
        // version and don't actually hit the DB so any key constraints etc. won't
        // have been applied yet so won't have triggered exceptions
        entityManager.flush();
        entityManager.clear();

        //then
        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("title", is("Simple collection")))
                .andExpect(jsonPath("description", is("Simple collection description")))
                .andExpect(jsonPath("visible", is(Boolean.valueOf("true"))));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldAddSuggestionToPublicCollection() throws Exception {

        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //when
        CollectionSuggestionCreationDto collectionSuggestionCreationDto = new CollectionSuggestionCreationDto();
        collectionSuggestionCreationDto.setComment("Example comment");
        collectionSuggestionCreationDto.setItemPersistentId("WfcKvG");

        String payload = TestJsonMapper.serializingObjectMapper().writeValueAsString(collectionSuggestionCreationDto);

        mvc.perform(post("/api/collections/{id}/suggestions", createdCollection.getId())
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk());

        //then - the default view shows only approved items: the suggestion is
        // not mixed in, but is counted
        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("title", is("Simple collection")))
                .andExpect(jsonPath("description", is("Simple collection description")))
                .andExpect(jsonPath("visible", is(Boolean.valueOf("true"))))
                .andExpect(jsonPath("collectionItems.items", Matchers.hasSize(0)))
                .andExpect(jsonPath("suggestionsCount", is(1)));

        // and - the owner sees the pending suggestion, with its comment
        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .param("suggested", "true")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("collectionItems.items", Matchers.hasSize(1)))
                .andExpect(jsonPath("collectionItems.items[0].persistentId", is("WfcKvG")))
                .andExpect(jsonPath("collectionItems.items[0].comment", is("Example comment")));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldNotAllowToAddSuggestionForNonExistingItem() throws Exception {

        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(false);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //when
        CollectionSuggestionCreationDto collectionSuggestionCreationDto = new CollectionSuggestionCreationDto();
        collectionSuggestionCreationDto.setComment("Example comment");
        collectionSuggestionCreationDto.setItemPersistentId("abc");

        String payload = TestJsonMapper.serializingObjectMapper().writeValueAsString(collectionSuggestionCreationDto);

        mvc.perform(post("/api/collections/{id}/suggestions", createdCollection.getId())
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isBadRequest());

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);

    }

    @Test
    void shouldGenerateMessageToUserWhileAddingSuggestionToCollection() throws Exception {

        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //when
        CollectionSuggestionCreationDto collectionSuggestionCreationDto = new CollectionSuggestionCreationDto();
        collectionSuggestionCreationDto.setComment("Example comment");
        collectionSuggestionCreationDto.setItemPersistentId("WfcKvG");

        String payload = TestJsonMapper.serializingObjectMapper().writeValueAsString(collectionSuggestionCreationDto);

        mvc.perform(post("/api/collections/{id}/suggestions", createdCollection.getId())
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk());

        //then
        mvc.perform(get("/api/inbox")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())

                .andExpect(jsonPath("messages", Matchers.hasSize(1)))
                .andExpect(jsonPath("messages[0].content", is("There is a new suggestion for your collection: Simple collection")));
        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }



    @Test
    void shouldChangeSuggestionStatusToApproved() throws Exception {
        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        CollectionSuggestionCreationDto collectionSuggestionCreationDto = new CollectionSuggestionCreationDto();
        collectionSuggestionCreationDto.setComment("Example comment");
        collectionSuggestionCreationDto.setItemPersistentId("WfcKvG");

        String payload = TestJsonMapper.serializingObjectMapper().writeValueAsString(collectionSuggestionCreationDto);

        mvc.perform(post("/api/collections/{id}/suggestions", createdCollection.getId())
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk());

        String retrievedCollection = mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .param("suggested", "true")
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("collectionItems.items", Matchers.hasSize(1)))
                .andExpect(jsonPath("collectionItems.items[0].persistentId", is("WfcKvG")))
                .andExpect(jsonPath("collectionItems.items[0].suggested", is(Boolean.valueOf("true"))))
                .andReturn().getResponse().getContentAsString();

        CollectionDto collectionDto = mapper.readValue(retrievedCollection, CollectionDto.class);

        //when
        CollectionSuggestionStatusActionDto suggestionStatusActionDto = new CollectionSuggestionStatusActionDto();
        suggestionStatusActionDto.setAction(CollectionSuggestionStatusActionDto.ACTION.APPROVE);

        String suggestionPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(suggestionStatusActionDto);

        mvc.perform(post("/api/collections/{id}/suggestions/{suggestionId}", createdCollection.getId(), collectionDto.getCollectionItems().getItems().getFirst().getId())
                        .content(suggestionPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk());

        //then
        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("collectionItems.items", Matchers.hasSize(1)))
                .andExpect(jsonPath("collectionItems.items[0].persistentId", is("WfcKvG")))
                .andExpect(jsonPath("collectionItems.items[0].suggested", is(Boolean.valueOf("false"))));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldChangeSuggestionStatusToRejected() throws Exception {
        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        CollectionSuggestionCreationDto collectionSuggestionCreationDto = new CollectionSuggestionCreationDto();
        collectionSuggestionCreationDto.setComment("Example comment");
        collectionSuggestionCreationDto.setItemPersistentId("WfcKvG");

        String payload = TestJsonMapper.serializingObjectMapper().writeValueAsString(collectionSuggestionCreationDto);

        mvc.perform(post("/api/collections/{id}/suggestions", createdCollection.getId())
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk());

        String retrievedCollection = mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .param("suggested", "true")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("collectionItems.items", Matchers.hasSize(1)))
                .andExpect(jsonPath("collectionItems.items[0].persistentId", is("WfcKvG")))
                .andExpect(jsonPath("collectionItems.items[0].suggested", is(Boolean.valueOf("true"))))
                .andReturn().getResponse().getContentAsString();

        CollectionDto collectionDto = mapper.readValue(retrievedCollection, CollectionDto.class);

        //when
        CollectionSuggestionStatusActionDto suggestionStatusActionDto = new CollectionSuggestionStatusActionDto();
        suggestionStatusActionDto.setAction(CollectionSuggestionStatusActionDto.ACTION.REJECT);

        String suggestionPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(suggestionStatusActionDto);

        mvc.perform(post("/api/collections/{id}/suggestions/{suggestionId}", createdCollection.getId(), collectionDto.getCollectionItems().getItems().getFirst().getId())
                        .content(suggestionPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk());

        //then
        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("collectionItems.items", Matchers.hasSize(0)));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldAllowUpdateToRemoveContributor() throws Exception {

        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionCreationContributorDto contributor = new CollectionCreationContributorDto();
        contributor.setActor(new ActorId(1L));
        contributor.setRole(new ActorRoleId("funder"));
        collection.getContributors().add(contributor);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //when - update with an empty list of contributors (equivalent to omitting
        // the field entirely, since both result in an empty incoming list)
        collection.getContributors().clear();
        String modifiedPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(collection);

        mvc.perform(put("/api/collections/{id}", createdCollection.getId())
                        .content(modifiedPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("contributors", hasSize(0)));

        // Flush the SQL and clear the persistence context so that
        // we can read the updated entity from the database in the next GET request.
        entityManager.flush();
        entityManager.clear();

        //then - the contributor row should have been deleted from the database.
        // this is the assertion that exercises orphanRemoval -- without it the row
        // would survive with its collection_id still set
        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("contributors", hasSize(0)));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldAllowUpdateToReplaceContributor() throws Exception {

        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionCreationContributorDto contributor = new CollectionCreationContributorDto();
        contributor.setActor(new ActorId(1L));
        contributor.setRole(new ActorRoleId("funder"));
        collection.getContributors().add(contributor);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //when - swap the contributor for a different actor/role combination
        contributor.setActor(new ActorId(2L));
        contributor.setRole(new ActorRoleId("author"));

        String modifiedPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(collection);

        mvc.perform(put("/api/collections/{id}", createdCollection.getId())
                        .content(modifiedPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("contributors", hasSize(1)))
                .andExpect(jsonPath("contributors[0].actor.id", is(2)))
                .andExpect(jsonPath("contributors[0].role.code", is("author")));

        entityManager.flush();
        entityManager.clear();

        // then - double check that this change was persisted to the database
        // and not just reflected in the in-memory entity
        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("contributors", hasSize(1)))
                .andExpect(jsonPath("contributors[0].actor.id", is(2)))
                .andExpect(jsonPath("contributors[0].role.code", is("author")));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldNotAllowToUpdateCollectionWithUnknownMediaId() throws Exception {

        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //when - update with a thumbnail referencing a mediaId that does not exist
        ItemMediaCore thumbnail = new ItemMediaCore();
        thumbnail.setInfo(new MediaDetailsId(UUID.randomUUID()));
        collection.setThumbnail(thumbnail);

        String modifiedPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(collection);

        mvc.perform(put("/api/collections/{id}", createdCollection.getId())
                        .content(modifiedPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("errors[0].field", is("thumbnail.info.mediaId")))
                .andExpect(jsonPath("errors[0].code", is("field.notExist")))
                .andExpect(jsonPath("errors[0].message", is("The media with the given mediaId does not exist")));

        entityManager.flush();
        entityManager.clear();

        //then - the update should have been rolled back so the collection should
        // still have no thumbnail
        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("thumbnail").doesNotExist());

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldIgnoreContainedItemsOnPut() throws Exception {

        //given - a collection with an approved item and a pending suggestion
        CollectionDto collection = createCollectionWithApprovedItemAndSuggestion(CONTRIBUTOR_JWT);
        String otherToolPersistentId = createTool("Item endpoints PUT ignored item");

        //when - the owner sends a PUT whose containedItems name a different item
        // (which under the old contract would have replaced the whole list)
        CollectionCreationDto update = new CollectionCreationDto();
        update.setTitle("Suggestion status test collection");
        update.setDescription("Simple collection description");
        update.setVisible(true);
        update.setContainedItems(List.of(otherToolPersistentId));

        mvc.perform(put("/api/collections/{id}", collection.getId())
                        .content(TestJsonMapper.serializingObjectMapper().writeValueAsString(update))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk());

        //then - the item list is untouched: the approved item is still there and
        // the pending suggestion was neither approved nor removed
        CollectionDto defaultView = fetchCollection(collection.getId());
        assertEquals(1, defaultView.getCollectionItems().getItems().size());
        assertEquals("Suggestion status approved item", defaultView.getCollectionItems().getItems().get(0).getTitle());

        CollectionDto suggestionsView = fetchCollection(collection.getId(), CONTRIBUTOR_JWT, true);
        assertEquals(1, suggestionsView.getCollectionItems().getItems().size());
        assertTrue(suggestionsView.getCollectionItems().getItems().get(0).isSuggested());
    }

    @Test
    void shouldReuseExistingCollectionItemsOnUpdate() throws Exception {

        //given - a collection containing an item
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);
        collection.getContainedItems().add("vHQEhe");

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        // capture the identity of the underlying CollectionItem row
        entityManager.flush();
        entityManager.clear();
        Collection before = entityManager.find(Collection.class, createdCollection.getId());
        assertEquals(1, before.getCollectionItems().size());
        Long collectionItemIdBefore = before.getCollectionItems().get(0).getId();

        //when - update the collection keeping the same item in it
        collection.setTitle("Updated collection");
        String modifiedPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(collection);

        mvc.perform(put("/api/collections/{id}", createdCollection.getId())
                        .content(modifiedPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk());

        entityManager.flush();
        entityManager.clear();

        //then - PUT does not modify the item list at all
        Collection after = entityManager.find(Collection.class, createdCollection.getId());
        assertEquals(1, after.getCollectionItems().size());
        assertEquals(collectionItemIdBefore, after.getCollectionItems().get(0).getId(),
                "existing CollectionItem should be re-used on update so comments/suggestion flags are not lost");

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldReturnNotRecommendedForNewCollection() throws Exception {

        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //then - the GET endpoint is public, so no Authorization header is needed
        mvc.perform(get("/api/collections/{collectionId}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("recommended", is(Boolean.valueOf("false"))));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldAllowModeratorToSetCollectionAsRecommended() throws Exception {

        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //when
        CollectionRecommendedDto recommendedDto = new CollectionRecommendedDto(true);
        String payload = TestJsonMapper.serializingObjectMapper().writeValueAsString(recommendedDto);

        mvc.perform(put("/api/collections/{collectionId}/recommended", createdCollection.getId())
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", MODERATOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("recommended", is(Boolean.valueOf("true"))));

        // Flush the SQL and clear the persistence context so that
        // we can read the updated entity from the database in the next GET request.
        entityManager.flush();
        entityManager.clear();

        //then - the flag should have been persisted to the database
        mvc.perform(get("/api/collections/{collectionId}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("recommended", is(Boolean.valueOf("true"))));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldAllowModeratorToUnsetCollectionRecommendedStatus() throws Exception {

        //given - a collection which a moderator has marked as recommended
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        CollectionRecommendedDto recommendedDto = new CollectionRecommendedDto(true);
        String recommendedPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(recommendedDto);

        mvc.perform(put("/api/collections/{collectionId}/recommended", createdCollection.getId())
                        .content(recommendedPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", MODERATOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("recommended", is(Boolean.valueOf("true"))));

        entityManager.flush();
        entityManager.clear();

        //then
        mvc.perform(get("/api/collections/{collectionId}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("recommended", is(Boolean.valueOf("true"))));

        //when - the moderator then unsets the flag
        CollectionRecommendedDto unrecommendedDto = new CollectionRecommendedDto(false);
        String unrecommendedPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(unrecommendedDto);

        mvc.perform(put("/api/collections/{collectionId}/recommended", createdCollection.getId())
                        .content(unrecommendedPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", MODERATOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("recommended", is(Boolean.valueOf("false"))));

        entityManager.flush();
        entityManager.clear();

        //then
        mvc.perform(get("/api/collections/{collectionId}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("recommended", is(Boolean.valueOf("false"))));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldNotAllowContributorToSetCollectionRecommendedStatus() throws Exception {

        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //when - a contributor does not have the MODERATOR authority, so the request
        // is rejected by the security filter chain. The 403 response has no JSON body,
        // so we only assert the status code here.
        CollectionRecommendedDto recommendedDto = new CollectionRecommendedDto(true);
        String payload = TestJsonMapper.serializingObjectMapper().writeValueAsString(recommendedDto);

        mvc.perform(put("/api/collections/{collectionId}/recommended", createdCollection.getId())
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isForbidden());

        entityManager.flush();
        entityManager.clear();

        //then - the flag should still be false
        mvc.perform(get("/api/collections/{collectionId}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("recommended", is(Boolean.valueOf("false"))));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldNotAllowNonAuthenticatedUserToSetCollectionRecommendedStatus() throws Exception {

        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //when - no Authorization header is sent with the PUT
        CollectionRecommendedDto recommendedDto = new CollectionRecommendedDto(true);
        String payload = TestJsonMapper.serializingObjectMapper().writeValueAsString(recommendedDto);

        //then
        mvc.perform(put("/api/collections/{collectionId}/recommended", createdCollection.getId())
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldReturnNotFoundWhenSettingRecommendedStatusForNonExistingCollection() throws Exception {

        //given - the PUT requires the MODERATOR authority, so we authenticate as a
        // moderator in order to reach the controller and get the 404 from the service
        CollectionRecommendedDto recommendedDto = new CollectionRecommendedDto(true);
        String payload = TestJsonMapper.serializingObjectMapper().writeValueAsString(recommendedDto);

        //then
        mvc.perform(put("/api/collections/{collectionId}/recommended", 999999)
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", MODERATOR_JWT))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldPreserveRecommendedStatusWhenCollectionIsUpdated() throws Exception {

        //given - a contributor creates a collection which a moderator marks as recommended
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        CollectionRecommendedDto recommendedDto = new CollectionRecommendedDto(true);
        String recommendedPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(recommendedDto);

        mvc.perform(put("/api/collections/{collectionId}/recommended", createdCollection.getId())
                        .content(recommendedPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", MODERATOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("recommended", is(Boolean.valueOf("true"))));

        entityManager.flush();
        entityManager.clear();

        mvc.perform(get("/api/collections/{collectionId}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("recommended", is(Boolean.valueOf("true"))));

        //when - the owner updates the collection. The update payload contains no
        // recommended field, as the flag can no longer be set via this endpoint,
        // so the update must leave the existing flag value untouched.
        collection.setTitle("Updated collection");
        String modifiedPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(collection);

        mvc.perform(put("/api/collections/{id}", createdCollection.getId())
                        .content(modifiedPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("title", is("Updated collection")))
                .andExpect(jsonPath("recommended", is(Boolean.valueOf("true"))));

        entityManager.flush();
        entityManager.clear();

        //then - the flag should still be set after the update
        mvc.perform(get("/api/collections/{collectionId}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("recommended", is(Boolean.valueOf("true"))));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldReturnBadRequestWhenRecommendedFlagIsMissingFromPutPayload() throws Exception {

        //given
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //when - the PUT body does not contain the recommended field
        mvc.perform(put("/api/collections/{collectionId}/recommended", createdCollection.getId())
                        .content("{}")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", MODERATOR_JWT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("errors[0].field", is("recommended")))
                .andExpect(jsonPath("errors[0].code", is("field.required")))
                .andExpect(jsonPath("errors[0].message", is("The recommended flag must be provided")));

        entityManager.flush();
        entityManager.clear();

        //then - the flag should be unchanged
        mvc.perform(get("/api/collections/{collectionId}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("recommended", is(Boolean.valueOf("false"))));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldReturnJsonErrorWhenSuggestedItemDoesNotExist() throws Exception {

        //given - a collection to suggest an item for
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        CollectionSuggestionCreationDto suggestion = new CollectionSuggestionCreationDto();
        suggestion.setItemPersistentId("doesNotExist");

        String payload = TestJsonMapper.serializingObjectMapper().writeValueAsString(suggestion);

        //when / then - same contract as above: JSON error body, not plain text
        mvc.perform(post("/api/collections/{id}/suggestions", createdCollection.getId())
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("errors[0].field", is("itemPersistentId")))
                .andExpect(jsonPath("errors[0].code", is("field.invalid")));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldEchoRequestedPageInCollectionsList() throws Exception {

        //given - at least one public collection so the list is non-empty
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //when / then - requests are 1-based, so the response must echo the
        // requested page (currently returns 0)
        mvc.perform(get("/api/collections")
                        .param("page", "1")
                        .param("perpage", "1")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("page", is(1)))
                .andExpect(jsonPath("perpage", is(1)));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldReturnCorrectPagesCountForCollectionItems() throws Exception {

        //given - a collection with two items
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);
        collection.setContainedItems(Arrays.asList("WfcKvG", "Xgufde"));

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        entityManager.flush();
        entityManager.clear();

        //when / then - two hits with perpage 1 means two pages, so page 2 of the
        // collection items must report pages: 2 (currently reports 0)
        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .param("page", "2")
                        .param("perpage", "1")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("collectionItems.hits", is(2)))
                .andExpect(jsonPath("collectionItems.perpage", is(1)))
                .andExpect(jsonPath("collectionItems.pages", is(2)));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldEchoRequestedPageInCollectionsListForOwnedByCallerMode() throws Exception {

        //given - a private collection owned by the caller, so only this read
        // mode can return it
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(false);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //when / then - requests are 1-based, so the response must echo the
        // requested page (this mode previously returned 0 like the public list)
        mvc.perform(get("/api/collections")
                        .param("readMode", "OWNED_BY_CALLER")
                        .param("page", "1")
                        .param("perpage", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("hits", Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("page", is(1)))
                .andExpect(jsonPath("perpage", is(1)));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldNotAllowToRecommendPrivateCollection() throws Exception {

        //given - a private collection
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(false);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        CollectionRecommendedDto recommendedDto = new CollectionRecommendedDto(true);
        String recommendedPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(recommendedDto);

        //when / then - only public collections can be recommended
        mvc.perform(put("/api/collections/{collectionId}/recommended", createdCollection.getId())
                        .content(recommendedPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", MODERATOR_JWT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("errors[0].field", is("recommended")))
                .andExpect(jsonPath("errors[0].code", is("field.invalid")))
                .andExpect(jsonPath("errors[0].message", is("Only public collections can be recommended")));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldClearRecommendedFlagWhenCollectionIsMadePrivate() throws Exception {

        //given - a public collection that a moderator has recommended
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Simple collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        CollectionRecommendedDto recommendedDto = new CollectionRecommendedDto(true);
        String recommendedPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(recommendedDto);

        mvc.perform(put("/api/collections/{collectionId}/recommended", createdCollection.getId())
                        .content(recommendedPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", MODERATOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("recommended", is(true)));

        //when - the owner makes the recommended collection private
        collection.setVisible(false);
        String modifiedPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(collection);

        mvc.perform(put("/api/collections/{id}", createdCollection.getId())
                        .content(modifiedPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("visible", is(false)))
                .andExpect(jsonPath("recommended", is(false)));

        entityManager.flush();
        entityManager.clear();

        //then - the reversion is persisted, checked via the flag's own endpoint
        // note we now have to do this as the owner of the collection, because
        // the endpoint now 404s for non-owners of private collections
        mvc.perform(get("/api/collections/{collectionId}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("recommended", is(false)));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldReturnPrivateCollectionToOwnerModeratorsAndAdministrators() throws Exception {

        //given - a private collection owned by a contributor
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Private collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(false);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        // the owner can see their own private collection
        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("title", is("Private collection")))
                .andExpect(jsonPath("visible", is(false)));

        // and so can moderators and administrators, even though they are not the owner
        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", MODERATOR_JWT))
                .andExpect(status().isOk());

        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk());

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldNotReturnPrivateCollectionToOtherUsers() throws Exception {

        //given - a private collection owned by a moderator
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Private collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(false);

        CollectionDto createdCollection = createCollection(collection, MODERATOR_JWT);

        // authenticated non-owners get a 404 rather than a 403, so the existence
        // of a private collection is not revealed
        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isNotFound());

        // and so do unauthenticated callers
        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());

        //cleanup
        removeCollection(createdCollection.getId(), MODERATOR_JWT);
    }

    @Test
    void shouldReturnCurrentItemVersionInCollectionItems() throws Exception {

        //given - a tool that is added to a new collection
        ToolCore tool = new ToolCore();
        tool.setLabel("Collection item original title");
        tool.setDescription("Original item description");

        String toolPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(tool);

        String toolResponse = mvc.perform(post("/api/tools-services")
                        .content(toolPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String toolPersistentId = TestJsonMapper.serializingObjectMapper()
                .readValue(toolResponse, ToolDto.class).getPersistentId();

        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Collection with renamed item");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);
        collection.setContainedItems(List.of(toolPersistentId));

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        // and - the collection initially shows the item's original data
        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("collectionItems.items[0].persistentId", is(toolPersistentId)))
                .andExpect(jsonPath("collectionItems.items[0].title", is("Collection item original title")))
                .andExpect(jsonPath("collectionItems.items[0].description", is("Original item description")));

        //when - the tool is renamed, creating a new version
        tool.setLabel("Collection item renamed title");
        tool.setDescription("Renamed item description");
        tool.setProperties(List.of());

        String renamedPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(tool);

        mvc.perform(put("/api/tools-services/{id}", toolPersistentId)
                        .content(renamedPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("label", is("Collection item renamed title")));

        //then - the collection must show the current version's data, not the
        // version that was current when the item was added
        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("collectionItems.items[0].persistentId", is(toolPersistentId)))
                .andExpect(jsonPath("collectionItems.items[0].title", is("Collection item renamed title")))
                .andExpect(jsonPath("collectionItems.items[0].description", is("Renamed item description")));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldReturnSuggestedByAndSuggestedAtForSuggestedCollectionItems() throws Exception {

        //given - a collection with an approved item and a pending suggestion
        CollectionDto collection = createCollectionWithApprovedItemAndSuggestion(CONTRIBUTOR_JWT);

        //when / then - the default (public) view carries neither the suggester
        // nor their comment
        mvc.perform(get("/api/collections/{id}", collection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("collectionItems.items[0].suggestedBy").doesNotExist())
                .andExpect(jsonPath("collectionItems.items[0].suggestedAt").doesNotExist());

        // and - the owner sees who suggested the item and when, in the standard
        // date format
        mvc.perform(get("/api/collections/{id}", collection.getId())
                        .param("suggested", "true")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("collectionItems.items[0].suggested", is(true)))
                .andExpect(jsonPath("collectionItems.items[0].comment", is("Please add this too")))
                .andExpect(jsonPath("collectionItems.items[0].suggestedBy.username", is("Moderator")))
                .andExpect(jsonPath("collectionItems.items[0].suggestedAt", hasDateFormat(ApiDateTimeFormatter.outputDateTimePattern)));
    }

    private String createTool(String label) throws Exception {
        ToolCore tool = new ToolCore();
        tool.setLabel(label);
        tool.setDescription("Simple tool description");

        String response = mvc.perform(post("/api/tools-services")
                        .content(TestJsonMapper.serializingObjectMapper().writeValueAsString(tool))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        return TestJsonMapper.serializingObjectMapper().readValue(response, ToolDto.class).getPersistentId();
    }

    @Test
    void shouldReturnOwnerInCollectionResponses() throws Exception {

        //given - a collection created by the contributor
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Owned collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //then - the detail response names the owner, without account details
        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("owner.username", is("Contributor")))
                .andExpect(jsonPath("owner.id").exists())
                .andExpect(jsonPath("owner.email").doesNotExist());

        // and - so does the public list
        mvc.perform(get("/api/collections")
                        .param("readMode", "PUBLIC")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("collections[0].owner.username", is("Contributor")));

        // and - the update response
        mvc.perform(put("/api/collections/{id}", createdCollection.getId())
                        .content(TestJsonMapper.serializingObjectMapper().writeValueAsString(collection))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("owner.username", is("Contributor")));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    private CollectionDto fetchCollection(Long collectionId) throws Exception {
        String response = mvc.perform(get("/api/collections/{id}", collectionId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return TestJsonMapper.serializingObjectMapper().readValue(response, CollectionDto.class);
    }

    private CollectionDto fetchCollection(Long collectionId, String jwt, boolean suggested) throws Exception {
        String response = mvc.perform(get("/api/collections/{id}", collectionId)
                        .param("suggested", String.valueOf(suggested))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", jwt))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return TestJsonMapper.serializingObjectMapper().readValue(response, CollectionDto.class);
    }

    private CollectionSuggestionCreationDto suggestionFor(String persistentId) {
        CollectionSuggestionCreationDto suggestion = new CollectionSuggestionCreationDto();
        suggestion.setItemPersistentId(persistentId);
        return suggestion;
    }

    private CollectionDto createCollectionWithApprovedItemAndSuggestion(String ownerJwt) throws Exception {
        String approvedToolPersistentId = createTool("Suggestion status approved item");
        String suggestedToolPersistentId = createTool("Suggestion status pending item");

        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Suggestion status test collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);
        collection.setContainedItems(List.of(approvedToolPersistentId));

        CollectionDto createdCollection = createCollection(collection, ownerJwt);

        CollectionSuggestionCreationDto suggestion = suggestionFor(suggestedToolPersistentId);
        suggestion.setComment("Please add this too");

        mvc.perform(post("/api/collections/{collectionId}/suggestions", createdCollection.getId())
                        .content(TestJsonMapper.serializingObjectMapper().writeValueAsString(suggestion))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", MODERATOR_JWT))
                .andExpect(status().isOk());

        // the suggestion is persisted via cascade at commit - flush so the entry
        // has an id within the test's open transaction
        entityManager.flush();
        entityManager.clear();

        return fetchCollection(createdCollection.getId());
    }

    @Test
    void shouldNotChangeStatusOfUnknownSuggestion() throws Exception {

        //given - a collection with an approved item and a pending suggestion
        CollectionDto collection = createCollectionWithApprovedItemAndSuggestion(CONTRIBUTOR_JWT);

        //when / then - an unknown suggestion id is a 404, not a silent no-op
        mvc.perform(post("/api/collections/{collectionId}/suggestions/{suggestionId}", collection.getId(), 999999)
                        .content("{\"action\": \"APPROVE\"}")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isNotFound());

        mvc.perform(post("/api/collections/{collectionId}/suggestions/{suggestionId}", collection.getId(), 999999)
                        .content("{\"action\": \"REJECT\"}")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldApprovePendingSuggestion() throws Exception {

        //given - a collection with an approved item and a pending suggestion
        CollectionDto collection = createCollectionWithApprovedItemAndSuggestion(CONTRIBUTOR_JWT);
        Long suggestionItemId = fetchCollection(collection.getId(), CONTRIBUTOR_JWT, true)
                .getCollectionItems().getItems().get(0).getId();

        //when - the owner approves the pending suggestion
        mvc.perform(post("/api/collections/{collectionId}/suggestions/{suggestionId}", collection.getId(), suggestionItemId)
                        .content("{\"action\": \"APPROVE\"}")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk());

        //then - the item remains in the collection and is no longer suggested:
        // the default view now contains both items
        CollectionDto updatedCollection = fetchCollection(collection.getId());
        assertEquals(2, updatedCollection.getCollectionItems().getItems().size());
        assertFalse(updatedCollection.getCollectionItems().getItems().get(1).isSuggested());
    }

    @Test
    void shouldRejectPendingSuggestion() throws Exception {

        //given - a collection with an approved item and a pending suggestion
        CollectionDto collection = createCollectionWithApprovedItemAndSuggestion(CONTRIBUTOR_JWT);
        Long suggestionItemId = fetchCollection(collection.getId(), CONTRIBUTOR_JWT, true)
                .getCollectionItems().getItems().get(0).getId();

        //when - the owner rejects the pending suggestion
        mvc.perform(post("/api/collections/{collectionId}/suggestions/{suggestionId}", collection.getId(), suggestionItemId)
                        .content("{\"action\": \"REJECT\"}")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk());

        //then - the suggested item is removed from the collection
        CollectionDto updatedCollection = fetchCollection(collection.getId());
        assertEquals(1, updatedCollection.getCollectionItems().getItems().size());
        assertEquals("Suggestion status approved item", updatedCollection.getCollectionItems().getItems().get(0).getTitle());
    }

    @Test
    void shouldAllowModeratorToChangeSuggestionStatus() throws Exception {

        //given - a collection owned by the contributor, with a pending suggestion
        CollectionDto collection = createCollectionWithApprovedItemAndSuggestion(CONTRIBUTOR_JWT);
        Long suggestionItemId = fetchCollection(collection.getId(), CONTRIBUTOR_JWT, true)
                .getCollectionItems().getItems().get(0).getId();

        //when - a moderator approves the pending suggestion (moderators can edit
        // and delete any collection, so they can moderate its suggestions too)
        mvc.perform(post("/api/collections/{collectionId}/suggestions/{suggestionId}", collection.getId(), suggestionItemId)
                        .content("{\"action\": \"APPROVE\"}")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", MODERATOR_JWT))
                .andExpect(status().isOk());

        //then
        CollectionDto updatedCollection = fetchCollection(collection.getId());
        assertFalse(updatedCollection.getCollectionItems().getItems().get(1).isSuggested());
    }

    @Test
    void shouldNotChangeStatusOfSuggestionFromAnotherCollection() throws Exception {

        //given - two collections of the same owner, each with a pending suggestion
        CollectionDto firstCollection = createCollectionWithApprovedItemAndSuggestion(CONTRIBUTOR_JWT);
        CollectionDto secondCollection = createCollectionWithApprovedItemAndSuggestion(CONTRIBUTOR_JWT);
        Long foreignSuggestionItemId = fetchCollection(secondCollection.getId(), CONTRIBUTOR_JWT, true)
                .getCollectionItems().getItems().get(0).getId();

        //when / then - a suggestion id from another collection is a 404, not a
        // silent no-op
        mvc.perform(post("/api/collections/{collectionId}/suggestions/{suggestionId}", firstCollection.getId(), foreignSuggestionItemId)
                        .content("{\"action\": \"REJECT\"}")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldNotChangeStatusOfApprovedItem() throws Exception {

        //given - a collection with an approved item and a pending suggestion
        CollectionDto collection = createCollectionWithApprovedItemAndSuggestion(CONTRIBUTOR_JWT);
        Long approvedItemId = fetchCollection(collection.getId())
                .getCollectionItems().getItems().get(0).getId();

        //when / then - the id of an approved item is not a pending suggestion:
        // approving or rejecting it must be a 400, and must leave the item alone
        mvc.perform(post("/api/collections/{collectionId}/suggestions/{suggestionId}", collection.getId(), approvedItemId)
                        .content("{\"action\": \"APPROVE\"}")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("errors[0].field", is("action")));

        mvc.perform(post("/api/collections/{collectionId}/suggestions/{suggestionId}", collection.getId(), approvedItemId)
                        .content("{\"action\": \"REJECT\"}")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("errors[0].field", is("action")));

        // and - the approved item is still in the collection (the default view
        // shows it; the untouched pending suggestion remains hidden)
        CollectionDto updatedCollection = fetchCollection(collection.getId());
        assertEquals(1, updatedCollection.getCollectionItems().getItems().size());
        assertEquals("Suggestion status approved item", updatedCollection.getCollectionItems().getItems().get(0).getTitle());
    }

    @Test
    void shouldNotSuggestDuplicateItem() throws Exception {

        //given - a collection with an approved item and a pending suggestion
        CollectionDto collection = createCollectionWithApprovedItemAndSuggestion(CONTRIBUTOR_JWT);
        String approvedItemPersistentId = fetchCollection(collection.getId())
                .getCollectionItems().getItems().get(0).getPersistentId();
        String pendingItemPersistentId = fetchCollection(collection.getId(), CONTRIBUTOR_JWT, true)
                .getCollectionItems().getItems().get(0).getPersistentId();

        //when / then - suggesting an item that is already in the collection,
        // approved or pending, is a 400 - not a duplicate entry
        mvc.perform(post("/api/collections/{collectionId}/suggestions", collection.getId())
                        .content(TestJsonMapper.serializingObjectMapper().writeValueAsString(suggestionFor(approvedItemPersistentId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", MODERATOR_JWT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("errors[0].field", is("itemPersistentId")));

        mvc.perform(post("/api/collections/{collectionId}/suggestions", collection.getId())
                        .content(TestJsonMapper.serializingObjectMapper().writeValueAsString(suggestionFor(pendingItemPersistentId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", MODERATOR_JWT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("errors[0].field", is("itemPersistentId")));

        // and - no duplicate entries were added: the suggestions view still holds
        // exactly one pending suggestion
        CollectionDto suggestionsView = fetchCollection(collection.getId(), CONTRIBUTOR_JWT, true);
        assertEquals(1, suggestionsView.getCollectionItems().getItems().size());
    }

    @Test
    void shouldNotAllowOtherUsersToChangeSuggestionStatus() throws Exception {

        //given - a collection owned by the moderator, with a pending suggestion
        CollectionDto collection = createCollectionWithApprovedItemAndSuggestion(MODERATOR_JWT);
        Long suggestionItemId = fetchCollection(collection.getId(), MODERATOR_JWT, true)
                .getCollectionItems().getItems().get(0).getId();

        //when / then - a user who is neither the owner nor a moderator may not
        // change suggestion statuses
        mvc.perform(post("/api/collections/{collectionId}/suggestions/{suggestionId}", collection.getId(), suggestionItemId)
                        .content("{\"action\": \"APPROVE\"}")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isForbidden());
    }

    private CollectionItemCreationDto itemFor(String persistentId) {
        CollectionItemCreationDto item = new CollectionItemCreationDto();
        item.setPersistentId(persistentId);
        return item;
    }

    @Test
    void shouldAddItemToCollection() throws Exception {

        //given - a collection without items and a tool that is not in it
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Item endpoints collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);
        String toolPersistentId = createTool("Item endpoints added item");

        //when - the owner adds the item via the dedicated endpoint
        mvc.perform(post("/api/collections/{collectionId}/items", createdCollection.getId())
                        .content(TestJsonMapper.serializingObjectMapper().writeValueAsString(itemFor(toolPersistentId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk());

        //then - the item is in the default view and the search index counts it
        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("collectionItems.items", hasSize(1)))
                .andExpect(jsonPath("collectionItems.items[0].persistentId", is(toolPersistentId)))
                .andExpect(jsonPath("collectionItems.items[0].suggested", is(false)));

        mvc.perform(get("/api/collection-search")
                        .param("q", "Item endpoints")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("collections[0].itemsCount", is(1)));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldNotAddItemAlreadyInCollection() throws Exception {

        //given - a collection with an approved item and a pending suggestion
        CollectionDto collection = createCollectionWithApprovedItemAndSuggestion(CONTRIBUTOR_JWT);
        String approvedItemPersistentId = fetchCollection(collection.getId())
                .getCollectionItems().getItems().get(0).getPersistentId();
        String pendingItemPersistentId = fetchCollection(collection.getId(), CONTRIBUTOR_JWT, true)
                .getCollectionItems().getItems().get(0).getPersistentId();

        //when / then - adding an item that is already in the collection, approved
        // or pending, is a 400
        mvc.perform(post("/api/collections/{collectionId}/items", collection.getId())
                        .content(TestJsonMapper.serializingObjectMapper().writeValueAsString(itemFor(approvedItemPersistentId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("errors[0].field", is("persistentId")));

        mvc.perform(post("/api/collections/{collectionId}/items", collection.getId())
                        .content(TestJsonMapper.serializingObjectMapper().writeValueAsString(itemFor(pendingItemPersistentId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("errors[0].field", is("persistentId")));
    }

    @Test
    void shouldNotAddUnknownItemToCollection() throws Exception {

        //given - a collection
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Item endpoints collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //when / then - an unknown persistentId is a 400
        mvc.perform(post("/api/collections/{collectionId}/items", createdCollection.getId())
                        .content(TestJsonMapper.serializingObjectMapper().writeValueAsString(itemFor("does-not-exist")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("errors[0].code", is("field.notExist")));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldNotAllowOtherUsersToAddItemToCollection() throws Exception {

        //given - a collection owned by the moderator
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Moderator owned collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionDto createdCollection = createCollection(collection, MODERATOR_JWT);
        String toolPersistentId = createTool("Item endpoints other user item");

        //when / then - a user who is neither the owner nor a moderator may not add items
        mvc.perform(post("/api/collections/{collectionId}/items", createdCollection.getId())
                        .content(TestJsonMapper.serializingObjectMapper().writeValueAsString(itemFor(toolPersistentId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isForbidden());

        //cleanup
        removeCollection(createdCollection.getId(), MODERATOR_JWT);
    }

    @Test
    void shouldRemoveItemFromCollection() throws Exception {

        //given - a collection with an approved item
        String toolPersistentId = createTool("Item endpoints removable item");

        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Item endpoints removal collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);
        collection.setContainedItems(List.of(toolPersistentId));

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        //when - the owner removes the item via the dedicated endpoint
        mvc.perform(delete("/api/collections/{collectionId}/items/{persistentId}", createdCollection.getId(), toolPersistentId)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk());

        //then - the item is gone from the default view and the search index
        mvc.perform(get("/api/collections/{id}", createdCollection.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("collectionItems.items", hasSize(0)));

        mvc.perform(get("/api/collection-search")
                        .param("q", "Item endpoints removal")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("collections[0].itemsCount", is(0)));

        //cleanup
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldNotRemoveItemOfAnotherCollection() throws Exception {

        //given - two collections; only the first contains the item
        String toolPersistentId = createTool("Item endpoints foreign item");

        CollectionCreationDto firstCollection = new CollectionCreationDto();
        firstCollection.setTitle("Item endpoints first collection");
        firstCollection.setDescription("Simple collection description");
        firstCollection.setVisible(true);
        firstCollection.setContainedItems(List.of(toolPersistentId));

        CollectionDto createdFirstCollection = createCollection(firstCollection, CONTRIBUTOR_JWT);

        CollectionCreationDto secondCollection = new CollectionCreationDto();
        secondCollection.setTitle("Item endpoints second collection");
        secondCollection.setDescription("Simple collection description");
        secondCollection.setVisible(true);

        CollectionDto createdSecondCollection = createCollection(secondCollection, CONTRIBUTOR_JWT);

        //when / then - removing the item via the second collection is a 404
        mvc.perform(delete("/api/collections/{collectionId}/items/{persistentId}", createdSecondCollection.getId(), toolPersistentId)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isNotFound());

        //cleanup
        removeCollection(createdFirstCollection.getId(), CONTRIBUTOR_JWT);
        removeCollection(createdSecondCollection.getId(), CONTRIBUTOR_JWT);
    }

    @Test
    void shouldNotRemovePendingSuggestionViaItemsEndpoint() throws Exception {

        //given - a collection with an approved item and a pending suggestion
        CollectionDto collection = createCollectionWithApprovedItemAndSuggestion(CONTRIBUTOR_JWT);
        String pendingItemPersistentId = fetchCollection(collection.getId(), CONTRIBUTOR_JWT, true)
                .getCollectionItems().getItems().get(0).getPersistentId();

        //when / then - pending suggestions change through the suggestion
        // endpoints only: removing one via the items endpoint is a 404, and the
        // suggestion is untouched
        mvc.perform(delete("/api/collections/{collectionId}/items/{persistentId}", collection.getId(), pendingItemPersistentId)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isNotFound());

        CollectionDto suggestionsView = fetchCollection(collection.getId(), CONTRIBUTOR_JWT, true);
        assertEquals(1, suggestionsView.getCollectionItems().getItems().size());
    }

    @Test
    void shouldNotAllowOtherUsersToRemoveItemFromCollection() throws Exception {

        //given - a collection owned by the moderator, with an approved item
        String toolPersistentId = createTool("Item endpoints moderator item");

        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Item endpoints moderator owned collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);
        collection.setContainedItems(List.of(toolPersistentId));

        CollectionDto createdCollection = createCollection(collection, MODERATOR_JWT);

        //when / then
        mvc.perform(delete("/api/collections/{collectionId}/items/{persistentId}", createdCollection.getId(), toolPersistentId)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isForbidden());

        //cleanup
        removeCollection(createdCollection.getId(), MODERATOR_JWT);
    }

    @Test
    void shouldPreservePendingSuggestionsOnPut() throws Exception {

        //given - a collection with an approved item and a pending suggestion
        CollectionDto collection = createCollectionWithApprovedItemAndSuggestion(CONTRIBUTOR_JWT);
        String approvedItemPersistentId = fetchCollection(collection.getId())
                .getCollectionItems().getItems().get(0).getPersistentId();

        //when - the owner updates the title, sending the unchanged item list
        CollectionCreationDto update = new CollectionCreationDto();
        update.setTitle("Suggestion status test collection (renamed)");
        update.setDescription("Simple collection description");
        update.setVisible(true);
        update.setContainedItems(List.of(approvedItemPersistentId));

        mvc.perform(put("/api/collections/{id}", collection.getId())
                        .content(TestJsonMapper.serializingObjectMapper().writeValueAsString(update))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk());

        //then - the pending suggestion (and its comment) survived the PUT
        CollectionDto suggestionsView = fetchCollection(collection.getId(), CONTRIBUTOR_JWT, true);
        assertEquals(1, suggestionsView.getCollectionItems().getItems().size());
        assertTrue(suggestionsView.getCollectionItems().getItems().get(0).isSuggested());
        assertEquals("Please add this too", suggestionsView.getCollectionItems().getItems().get(0).getComment());
    }

    @Test
    void shouldRemoveDeletedCollectionFromItemSearchDocuments() throws Exception {

        //given - a collection containing an item
        String toolPersistentId = createTool("Deleted collection item doc test");

        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Deleted collection item doc test collection");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);
        collection.setContainedItems(List.of(toolPersistentId));

        CollectionDto createdCollection = createCollection(collection, CONTRIBUTOR_JWT);

        // sanity - the item document lists the collection
        SolrQuery solrQuery = new SolrQuery("persistent_id:\"" + toolPersistentId + "\"");
        QueryResponse results = solrClient.query(IndexItem.COLLECTION_NAME, solrQuery, SolrRequest.METHOD.POST);
        assertEquals(1, results.getResults().size());
        assertTrue(((java.util.Collection<String>) results.getResults().getFirst().get(IndexItem.COLLECTIONS_FIELD))
                .contains(createdCollection.getId() + ""));

        //when - the collection is deleted
        removeCollection(createdCollection.getId(), CONTRIBUTOR_JWT);

        //then - the item document no longer references the deleted collection:
        // it was only in that one collection, so removing the membership drops
        // the collections field from the document entirely
        results = solrClient.query(IndexItem.COLLECTION_NAME, solrQuery, SolrRequest.METHOD.POST);
        assertEquals(1, results.getResults().size());
        assertNull(results.getResults().getFirst().get(IndexItem.COLLECTIONS_FIELD),
                "the item document should no longer reference any collection");
    }
}
