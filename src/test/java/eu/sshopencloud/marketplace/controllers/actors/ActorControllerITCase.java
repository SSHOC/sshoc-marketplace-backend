package eu.sshopencloud.marketplace.controllers.actors;

import com.fasterxml.jackson.databind.ObjectMapper;
import eu.sshopencloud.marketplace.conf.TestJsonMapper;
import eu.sshopencloud.marketplace.conf.auth.LogInTestClient;
import eu.sshopencloud.marketplace.dto.actors.*;
import eu.sshopencloud.marketplace.dto.collections.CollectionCreationContributorDto;
import eu.sshopencloud.marketplace.dto.collections.CollectionCreationDto;
import eu.sshopencloud.marketplace.dto.collections.CollectionDto;
import eu.sshopencloud.marketplace.dto.items.ItemContributorDto;
import eu.sshopencloud.marketplace.dto.tools.ToolDto;
import eu.sshopencloud.marketplace.model.actors.Actor;
import jakarta.persistence.EntityManager;
import lombok.extern.slf4j.Slf4j;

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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.hamcrest.collection.IsCollectionWithSize.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@ExtendWith(SpringExtension.class)
@SpringBootTest()
@DirtiesContext
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.MethodName.class)
@Slf4j
@Transactional
class ActorControllerITCase {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private EntityManager entityManager;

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
    void shouldReturnActors() throws Exception {

        mvc.perform(get("/api/actors")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    void shouldReturnActor() throws Exception {
        Integer actorId = 5;

        mvc.perform(get("/api/actors/{id}", actorId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("id", is(actorId)))
                .andExpect(jsonPath("name", is("John Smith")))
                .andExpect(jsonPath("website", is("https://example.com/")))
                .andExpect(jsonPath("affiliations", hasSize(1)))
                .andExpect(jsonPath("affiliations[0].id", is(3)))
                .andExpect(jsonPath("affiliations[0].name", is("SSHOC project consortium")))
                .andExpect(jsonPath("affiliations[0].website", is("https://sshopencloud.eu/")));
    }

    @Test
    void shouldReturnActorForModerator() throws Exception {
        Integer actorId = 5;

        mvc.perform(get("/api/actors/{id}", actorId)
                        .header("Authorization", MODERATOR_JWT)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("id", is(actorId)))
                .andExpect(jsonPath("name", is("John Smith")))
                .andExpect(jsonPath("website", is("https://example.com/")))
                .andExpect(jsonPath("email", is("john@example.com")))
                .andExpect(jsonPath("affiliations", hasSize(1)))
                .andExpect(jsonPath("affiliations[0].id", is(3)))
                .andExpect(jsonPath("affiliations[0].name", is("SSHOC project consortium")))
                .andExpect(jsonPath("affiliations[0].website", is("https://sshopencloud.eu/")));
    }
    @Test
    void shouldReturnActorWithItems() throws Exception {
        Integer actorId = 5;

        mvc.perform(get("/api/actors/{id}", actorId)
                        .param("items", "true")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("id", is(actorId)))
                .andExpect(jsonPath("name", is("John Smith")))
                .andExpect(jsonPath("website", is("https://example.com/")))
                .andExpect(jsonPath("affiliations", hasSize(1)))
                .andExpect(jsonPath("affiliations[0].id", is(3)))
                .andExpect(jsonPath("affiliations[0].name", is("SSHOC project consortium")))
                .andExpect(jsonPath("affiliations[0].website", is("https://sshopencloud.eu/")))
                .andExpect(jsonPath("items", hasSize(4)))
                .andExpect(jsonPath("items[0].persistentId", is("n21Kfc")))
                .andExpect(jsonPath("items[0].category", is("tool-or-service")))
                .andExpect(jsonPath("items[1].persistentId", is("heBAGQ")))
                .andExpect(jsonPath("items[1].category", is("training-material")))
                .andExpect(jsonPath("items[2].persistentId", is("JmBgWa")))
                .andExpect(jsonPath("items[2].category", is("training-material")))
                .andExpect(jsonPath("items[3].persistentId", is("Xgufde")))
                .andExpect(jsonPath("items[3].category", is("tool-or-service")));
    }

    @Test
    void shouldReturnActorWithoutItems() throws Exception {
        Integer actorId = 5;

        mvc.perform(get("/api/actors/{id}", actorId)
                        .param("items", "false")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("id", is(actorId)))
                .andExpect(jsonPath("name", is("John Smith")))
                .andExpect(jsonPath("website", is("https://example.com/")))
                .andExpect(jsonPath("affiliations", hasSize(1)))
                .andExpect(jsonPath("affiliations[0].id", is(3)))
                .andExpect(jsonPath("affiliations[0].name", is("SSHOC project consortium")))
                .andExpect(jsonPath("affiliations[0].website", is("https://sshopencloud.eu/")))
                .andExpect(jsonPath("items").doesNotExist());
    }

    @Test
    void shouldNotReturnActorWhenNotExist() throws Exception {
        Integer actorId = 51;

        mvc.perform(get("/api/actors/{id}", actorId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldCreateActorWithoutAffiliations() throws Exception {
        ActorCore actor = new ActorCore();
        actor.setName("Test actor");
        actor.setWebsite("http://www.example.org");
        actor.setEmail("test@example.org");

        String payload = mapper.writeValueAsString(actor);
        log.debug("JSON: " + payload);

        mvc.perform(post("/api/actors")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("name", is("Test actor")))
                .andExpect(jsonPath("website", is("http://www.example.org")))
                .andExpect(jsonPath("affiliations", hasSize(0)));
    }

    @Test
    void shouldCreateActorWithAffiliations() throws Exception {
        ActorCore actor = new ActorCore();
        actor.setName("Test actor");
        actor.setEmail("test@example.org");
        List<ActorId> affiliations = new ArrayList<>();
        ActorId affiliation1 = new ActorId();
        affiliation1.setId(1L);
        affiliations.add(affiliation1);
        ActorId affiliation2 = new ActorId();
        affiliation2.setId(4L);
        affiliations.add(affiliation2);
        actor.setAffiliations(affiliations);

        String payload = mapper.writeValueAsString(actor);
        log.debug("JSON: " + payload);

        mvc.perform(post("/api/actors")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("name", is("Test actor")))
                .andExpect(jsonPath("affiliations", hasSize(2)))
                .andExpect(jsonPath("affiliations[0].name", is("Austrian Academy of Sciences")))
                .andExpect(jsonPath("affiliations[1].name", is("CESSDA")))
                .andExpect(jsonPath("affiliations[1].email", is("cessda@cessda.eu")));
    }

    @Test
    void shouldCreateActorWithExternalId() throws Exception {
        ActorCore actor = new ActorCore();
        actor.setName("Test actor");
        actor.setEmail("test@example.org");
        actor.setAffiliations(List.of(new ActorId(1L)));
        actor.setExternalIds(List.of(
                new ActorExternalIdCore(new ActorSourceId("DBLP"), "Gray_0001:Jim")
        ));

        String payload = mapper.writeValueAsString(actor);

        String actorJson = mvc.perform(
                        post("/api/actors")
                                .content(payload)
                                .contentType(MediaType.APPLICATION_JSON)
                                .header("Authorization", CONTRIBUTOR_JWT)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("id", notNullValue()))
                .andExpect(jsonPath("name", is("Test actor")))
                .andExpect(jsonPath("externalIds", hasSize(1)))
                .andExpect(jsonPath("externalIds[0].identifierService.code", is("DBLP")))
                .andExpect(jsonPath("externalIds[0].identifierService.label", is("DBLP")))
                .andExpect(jsonPath("externalIds[0].identifierService.urlTemplate", is("https://dblp.org/pid/{source-actor-id}.html")))
                .andExpect(jsonPath("externalIds[0].identifier", is("Gray_0001:Jim")))
                .andExpect(jsonPath("affiliations", hasSize(1)))
                .andExpect(jsonPath("affiliations[0].name", is("Austrian Academy of Sciences")))
                .andReturn().getResponse().getContentAsString();

        ActorDto actorDto = mapper.readValue(actorJson, ActorDto.class);

        mvc.perform(get("/api/actors/{actorId}", actorDto.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("id", is(actorDto.getId().intValue())))
                .andExpect(jsonPath("name", is("Test actor")))
                .andExpect(jsonPath("externalIds", hasSize(1)))
                .andExpect(jsonPath("externalIds[0].identifierService.code", is("DBLP")))
                .andExpect(jsonPath("externalIds[0].identifierService.label", is("DBLP")))
                .andExpect(jsonPath("externalIds[0].identifierService.urlTemplate", is("https://dblp.org/pid/{source-actor-id}.html")))
                .andExpect(jsonPath("externalIds[0].identifier", is("Gray_0001:Jim")))
                .andExpect(jsonPath("affiliations", hasSize(1)))
                .andExpect(jsonPath("affiliations[0].name", is("Austrian Academy of Sciences")));
    }

    @Test
    void shouldCreateActorWithExternalIds() throws Exception {
        ActorCore actor = new ActorCore();
        actor.setName("Test actor");
        actor.setEmail("test@example.org");
        actor.setAffiliations(List.of(new ActorId(4L)));
        actor.setExternalIds(List.of(
                new ActorExternalIdCore(new ActorSourceId("ORCID"), "0000-0000-0000-1234"),
                new ActorExternalIdCore(new ActorSourceId("Wikidata"), "q42")
        ));

        String payload = mapper.writeValueAsString(actor);

        String actorJson = mvc.perform(
                        post("/api/actors")
                                .content(payload)
                                .contentType(MediaType.APPLICATION_JSON)
                                .header("Authorization", CONTRIBUTOR_JWT)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("id", notNullValue()))
                .andExpect(jsonPath("name", is("Test actor")))
                .andExpect(jsonPath("externalIds", hasSize(2)))
                .andExpect(jsonPath("externalIds[0].identifierService.code", is("ORCID")))
                .andExpect(jsonPath("externalIds[0].identifierService.label", is("ORCID")))
                .andExpect(jsonPath("externalIds[0].identifierService.urlTemplate", is("https://orcid.org/{source-actor-id}")))
                .andExpect(jsonPath("externalIds[0].identifier", is("0000-0000-0000-1234")))
                .andExpect(jsonPath("externalIds[1].identifierService.code", is("Wikidata")))
                .andExpect(jsonPath("externalIds[1].identifierService.label", is("Wikidata")))
                .andExpect(jsonPath("externalIds[1].identifierService.urlTemplate", is("https://www.wikidata.org/wiki/{source-actor-id}")))
                .andExpect(jsonPath("externalIds[1].identifier", is("q42")))
                .andExpect(jsonPath("affiliations", hasSize(1)))
                .andExpect(jsonPath("affiliations[0].name", is("CESSDA")))
                .andExpect(jsonPath("affiliations[0].email", is("cessda@cessda.eu")))
                .andReturn().getResponse().getContentAsString();

        ActorDto actorDto = mapper.readValue(actorJson, ActorDto.class);

        mvc.perform(get("/api/actors/{actorId}", actorDto.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("id", is(actorDto.getId().intValue())))
                .andExpect(jsonPath("name", is("Test actor")))
                .andExpect(jsonPath("externalIds", hasSize(2)))
                .andExpect(jsonPath("externalIds[0].identifierService.code", is("ORCID")))
                .andExpect(jsonPath("externalIds[0].identifierService.label", is("ORCID")))
                .andExpect(jsonPath("externalIds[0].identifierService.urlTemplate", is("https://orcid.org/{source-actor-id}")))
                .andExpect(jsonPath("externalIds[0].identifier", is("0000-0000-0000-1234")))
                .andExpect(jsonPath("externalIds[1].identifierService.code", is("Wikidata")))
                .andExpect(jsonPath("externalIds[1].identifierService.label", is("Wikidata")))
                .andExpect(jsonPath("externalIds[1].identifier", is("q42")))
                .andExpect(jsonPath("externalIds[1].identifierService.urlTemplate", is("https://www.wikidata.org/wiki/{source-actor-id}")))
                .andExpect(jsonPath("affiliations", hasSize(1)))
                .andExpect(jsonPath("affiliations[0].name", is("CESSDA")))
                .andExpect(jsonPath("affiliations[0].email", is("cessda@cessda.eu")));
    }

    @Test
    void shouldNotCreateActorWithUnknownExternalId() throws Exception {
        ActorCore actor = new ActorCore();
        actor.setName("Test actor");
        actor.setEmail("test@example.org");
        actor.setAffiliations(List.of(new ActorId(2L)));
        actor.setExternalIds(List.of(
                new ActorExternalIdCore(new ActorSourceId("Wikidata"), "q42"),
                new ActorExternalIdCore(new ActorSourceId("Wikidata"), "q42")
        ));

        String payload = mapper.writeValueAsString(actor);

        mvc.perform(
                        post("/api/actors")
                                .content(payload)
                                .contentType(MediaType.APPLICATION_JSON)
                                .header("Authorization", CONTRIBUTOR_JWT)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("errors[0].code", is("field.duplicateEntry")));
    }

    @Test
    void shouldNotCreateActorWithDuplicateExternalId() throws Exception {
        ActorCore actor = new ActorCore();
        actor.setName("Test actor");
        actor.setEmail("test@example.org");
        actor.setAffiliations(List.of(new ActorId(2L)));
        actor.setExternalIds(List.of(
                new ActorExternalIdCore(new ActorSourceId("None"), "Void")
        ));

        String payload = mapper.writeValueAsString(actor);

        mvc.perform(
                        post("/api/actors")
                                .content(payload)
                                .contentType(MediaType.APPLICATION_JSON)
                                .header("Authorization", CONTRIBUTOR_JWT)
                )
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldNotCreateActorWithMalformedWebsiteAndEmail() throws Exception {
        ActorCore actor = new ActorCore();
        actor.setName("Test malformed actor");
        actor.setWebsite("Malformed Website");
        actor.setEmail("Malformed Email");

        String payload = TestJsonMapper.serializingObjectMapper().writeValueAsString(actor);
        log.debug("JSON: " + payload);

        mvc.perform(post("/api/actors")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", CONTRIBUTOR_JWT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("errors[0].field", is("website")))
                .andExpect(jsonPath("errors[0].code", is("field.invalid")))
                .andExpect(jsonPath("errors[0].message", notNullValue()))
                .andExpect(jsonPath("errors[1].field", is("email")))
                .andExpect(jsonPath("errors[1].code", is("field.invalid")))
                .andExpect(jsonPath("errors[1].message", notNullValue()));

    }

    @Test
    void shouldNotCreateActorWhenAffiliationNotExist() throws Exception {
        ActorCore actor = new ActorCore();
        actor.setName("Test actor");
        actor.setEmail("test@example.org");
        List<ActorId> affiliations = new ArrayList<>();
        ActorId affiliation1 = new ActorId();
        affiliation1.setId(100L);
        affiliations.add(affiliation1);
        ActorId affiliation2 = new ActorId();
        affiliation2.setId(4L);
        affiliations.add(affiliation2);
        actor.setAffiliations(affiliations);

        String payload = TestJsonMapper.serializingObjectMapper().writeValueAsString(actor);
        log.debug("JSON: " + payload);

        mvc.perform(post("/api/actors")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", MODERATOR_JWT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("errors[0].field", is("affiliations[0].id")))
                .andExpect(jsonPath("errors[0].code", is("field.notExist")))
                .andExpect(jsonPath("errors[0].message", notNullValue()));
    }

    @Test
    void shouldUpdateActorWithoutAffiliations() throws Exception {
        Integer actorId = 2;

        ActorCore actor = new ActorCore();
        actor.setName("Test actor");
        actor.setWebsite("http://www.example.org");
        actor.setEmail("test@example.org");

        String payload = TestJsonMapper.serializingObjectMapper().writeValueAsString(actor);
        log.debug("JSON: " + payload);

        mvc.perform(put("/api/actors/{id}", actorId)
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", MODERATOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("id", is(actorId)))
                .andExpect(jsonPath("name", is("Test actor")))
                .andExpect(jsonPath("website", is("http://www.example.org")))
                .andExpect(jsonPath("email", is("test@example.org")))
                .andExpect(jsonPath("externalIds", hasSize(0)))
                .andExpect(jsonPath("affiliations", hasSize(0)));
    }

    @Test
    void shouldUpdateActorWithAffiliations() throws Exception {
        Integer actorId = 2;

        ActorCore actor = new ActorCore();
        actor.setName("Test actor");
        actor.setEmail("test@example.org");
        List<ActorId> affiliations = new ArrayList<>();
        ActorId affiliation1 = new ActorId();
        affiliation1.setId(1L);
        affiliations.add(affiliation1);
        ActorId affiliation2 = new ActorId();
        affiliation2.setId(4L);
        affiliations.add(affiliation2);
        actor.setAffiliations(affiliations);

        String payload = TestJsonMapper.serializingObjectMapper().writeValueAsString(actor);
        log.debug("JSON: " + payload);

        mvc.perform(put("/api/actors/{id}", actorId)
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", MODERATOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("name", is("Test actor")))
                .andExpect(jsonPath("email", is("test@example.org")))
                .andExpect(jsonPath("affiliations", hasSize(2)))
                .andExpect(jsonPath("affiliations[0].name", is("Austrian Academy of Sciences")))
                .andExpect(jsonPath("affiliations[1].name", is("CESSDA")))
                .andExpect(jsonPath("affiliations[1].email", is("cessda@cessda.eu")));
    }

    @Test
    void shouldNotUpdateActorWhenAffiliationNotExist() throws Exception {
        Integer actorId = 2;

        ActorCore actor = new ActorCore();
        actor.setName("Test actor");
        actor.setEmail("test@example.org");
        List<ActorId> affiliations = new ArrayList<>();
        ActorId affiliation1 = new ActorId();
        affiliation1.setId(100L);
        affiliations.add(affiliation1);
        ActorId affiliation2 = new ActorId();
        affiliation2.setId(4L);
        affiliations.add(affiliation2);
        actor.setAffiliations(affiliations);

        String payload = TestJsonMapper.serializingObjectMapper().writeValueAsString(actor);
        log.debug("JSON: " + payload);

        mvc.perform(put("/api/actors/{id}", actorId)
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("errors[0].field", is("affiliations[0].id")))
                .andExpect(jsonPath("errors[0].code", is("field.notExist")))
                .andExpect(jsonPath("errors[0].message", notNullValue()));
    }

    @Test
    void shouldUpdateActorAndModifyExternalIds() throws Exception {
        ActorCore actor = new ActorCore();
        actor.setName("Test actor");
        actor.setEmail("test@example.org");
        actor.setAffiliations(List.of(new ActorId(2L)));

        String payload = mapper.writeValueAsString(actor);

        String actorJson = mvc.perform(
                        post("/api/actors")
                                .content(payload)
                                .contentType(MediaType.APPLICATION_JSON)
                                .header("Authorization", CONTRIBUTOR_JWT)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("id", notNullValue()))
                .andExpect(jsonPath("externalIds", hasSize(0)))
                .andReturn().getResponse().getContentAsString();

        ActorDto actorDto = mapper.readValue(actorJson, ActorDto.class);
        int actorId = actorDto.getId().intValue();

        actor.setExternalIds(List.of(
                new ActorExternalIdCore(new ActorSourceId("ORCID"), "0000-0000-0000-1234"),
                new ActorExternalIdCore(new ActorSourceId("Wikidata"), "q42")
        ));

        payload = mapper.writeValueAsString(actor);

        mvc.perform(
                        put("/api/actors/{id}", actorId)
                                .content(payload)
                                .contentType(MediaType.APPLICATION_JSON)
                                .header("Authorization", CONTRIBUTOR_JWT)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("id", is(actorId)))
                .andExpect(jsonPath("externalIds", hasSize(2)))
                .andExpect(jsonPath("externalIds[0].identifierService.code", is("ORCID")))
                .andExpect(jsonPath("externalIds[0].identifierService.label", is("ORCID")))
                .andExpect(jsonPath("externalIds[0].identifierService.urlTemplate", is("https://orcid.org/{source-actor-id}")))
                .andExpect(jsonPath("externalIds[0].identifier", is("0000-0000-0000-1234")))
                .andExpect(jsonPath("externalIds[1].identifierService.code", is("Wikidata")))
                .andExpect(jsonPath("externalIds[1].identifierService.label", is("Wikidata")))
                .andExpect(jsonPath("externalIds[1].identifierService.urlTemplate", is("https://www.wikidata.org/wiki/{source-actor-id}")))
                .andExpect(jsonPath("externalIds[1].identifier", is("q42")));

        actor.setExternalIds(List.of(
                new ActorExternalIdCore(new ActorSourceId("DBLP"), "Gray_0001:Jim"),
                new ActorExternalIdCore(new ActorSourceId("Wikidata"), "q42")
        ));

        payload = mapper.writeValueAsString(actor);

        mvc.perform(
                        put("/api/actors/{id}", actorId)
                                .content(payload)
                                .contentType(MediaType.APPLICATION_JSON)
                                .header("Authorization", CONTRIBUTOR_JWT)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("id", is(actorId)))
                .andExpect(jsonPath("externalIds", hasSize(2)))
                .andExpect(jsonPath("externalIds[0].identifierService.code", is("DBLP")))
                .andExpect(jsonPath("externalIds[0].identifierService.label", is("DBLP")))
                .andExpect(jsonPath("externalIds[0].identifierService.urlTemplate", is("https://dblp.org/pid/{source-actor-id}.html")))
                .andExpect(jsonPath("externalIds[0].identifier", is("Gray_0001:Jim")))
                .andExpect(jsonPath("externalIds[1].identifierService.code", is("Wikidata")))
                .andExpect(jsonPath("externalIds[1].identifierService.label", is("Wikidata")))
                .andExpect(jsonPath("externalIds[1].identifierService.urlTemplate", is("https://www.wikidata.org/wiki/{source-actor-id}")))
                .andExpect(jsonPath("externalIds[1].identifier", is("q42")));
    }

    @Test
    void shouldNotUpdateActorWithUnknownExternalId() throws Exception {
        ActorCore actor = new ActorCore();
        actor.setName("Test actor");
        actor.setEmail("test@example.org");
        actor.setAffiliations(List.of(new ActorId(2L)));
        actor.setExternalIds(List.of(
                new ActorExternalIdCore(new ActorSourceId("ORCID"), "0000-0000-0000-1234"),
                new ActorExternalIdCore(new ActorSourceId("None"), "Void")
        ));

        String payload = mapper.writeValueAsString(actor);

        mvc.perform(
                        put("/api/actors/{actorId}", 2)
                                .content(payload)
                                .contentType(MediaType.APPLICATION_JSON)
                                .header("Authorization", CONTRIBUTOR_JWT)
                )
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldNotUpdateActorWhenNotExist() throws Exception {
        Integer actorId = 99;

        ActorCore actor = new ActorCore();
        actor.setName("Test actor");
        actor.setWebsite("http://www.example.org");
        actor.setEmail("test@example.org");

        String payload = TestJsonMapper.serializingObjectMapper().writeValueAsString(actor);
        log.debug("JSON: " + payload);

        mvc.perform(put("/api/actors/{id}", actorId)
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldForceDeleteActor() throws Exception {
        ActorCore actor = new ActorCore();
        actor.setName("Actor to delete");
        actor.setEmail("test@example.org");

        String payload = TestJsonMapper.serializingObjectMapper().writeValueAsString(actor);
        log.debug("JSON: " + payload);

        String jsonResponse = mvc.perform(post("/api/actors")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        ActorDto actorDto = TestJsonMapper.serializingObjectMapper().readValue(jsonResponse, ActorDto.class);

        // give the actor a collection contribution. Unlike active items, a collection
        // contribution does not block force deletion - it should be scrubbed instead,
        // so the collection must survive without the contributor afterwards
        CollectionCreationDto collection = new CollectionCreationDto();
        collection.setTitle("Collection referencing force-deleted actor");
        collection.setDescription("Simple collection description");
        collection.setVisible(true);

        CollectionCreationContributorDto collectionContributor = new CollectionCreationContributorDto();
        collectionContributor.setActor(new ActorId(actorDto.getId()));
        collectionContributor.setRole(new ActorRoleId("author"));
        collection.getContributors().add(collectionContributor);

        String collectionPayload = TestJsonMapper.serializingObjectMapper().writeValueAsString(collection);

        String collectionResponse = mvc.perform(post("/api/collections")
                        .content(collectionPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        CollectionDto collectionDto = TestJsonMapper.serializingObjectMapper().readValue(collectionResponse, CollectionDto.class);

        // make sure the collection and its contributor are actually in the database
        // before the force delete, and take a "before" snapshot
        entityManager.flush();
        entityManager.clear();

        mvc.perform(get("/api/collections/{id}", collectionDto.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("contributors[0].actor.name", is("Actor to delete")));

        // add the actor as an item contributor and remove it again - an active item
        // contribution would make the force delete refuse, unlike collection contributions
        String gephi = mvc.perform(get("/api/tools-services/{id}", "Xgufde")
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        ToolDto gephiTool = TestJsonMapper.serializingObjectMapper().readValue(gephi, ToolDto.class);
        List<ItemContributorDto> originalContributors = new ArrayList<>(gephiTool.getContributors());
        List<ItemContributorDto> newContributors = new ArrayList<>(gephiTool.getContributors());
        ItemContributorDto newContributor = new ItemContributorDto();
        newContributor.setActor(actorDto);
        ActorRoleDto actorRoleDto = new ActorRoleDto();
        actorRoleDto.setCode("contributor");
        actorRoleDto.setLabel("Contributor");
        actorRoleDto.setOrd(1);
        newContributor.setRole(actorRoleDto);
        newContributors.add(newContributor);
        gephiTool.setContributors(newContributors);

        String payloadGehpi = TestJsonMapper.serializingObjectMapper().writeValueAsString(gephiTool);

        mvc.perform(put("/api/tools-services/{id}", gephiTool.getPersistentId())
                        .content(payloadGehpi)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", MODERATOR_JWT))
                .andExpect(status().isOk());

        gephiTool.setContributors(originalContributors);
        payloadGehpi = TestJsonMapper.serializingObjectMapper().writeValueAsString(gephiTool);

        mvc.perform(put("/api/tools-services/{id}", gephiTool.getPersistentId())
                        .content(payloadGehpi)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", MODERATOR_JWT))
                .andExpect(status().isOk());

        Long actorId = actorDto.getId();

        // double check that a normal delete without force fails, and that a force delete succeeds
        mvc.perform(delete("/api/actors/{id}", actorId)
                        .header("Authorization", MODERATOR_JWT))
                .andExpect(status().isBadRequest());

        mvc.perform(delete("/api/actors/{id}?force=true", actorId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk());

        // the contributor scrub is a bulk delete and runs immediately, but the actor
        // delete itself is deferred until flush - flush and clear so the assertions
        // below see the real database state rather than stale managed entities
        entityManager.flush();
        entityManager.clear();

        // the actor is gone
        mvc.perform(get("/api/actors/{id}", actorId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isNotFound());

        // the collection survives, without the contributor
        mvc.perform(get("/api/collections/{id}", collectionDto.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("title", is("Collection referencing force-deleted actor")))
                .andExpect(jsonPath("contributors", Matchers.empty()));

        //cleanup
        mvc.perform(delete("/api/collections/{id}", collectionDto.getId())
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk());
    }

    @Test
    void shouldDeleteActor() throws Exception {
        ActorCore actor = new ActorCore();
        actor.setName("Actor to delete");
        actor.setEmail("test@example.org");
        List<ActorId> affiliations = new ArrayList<>();
        ActorId affiliation1 = new ActorId();
        affiliation1.setId(1L);
        affiliations.add(affiliation1);
        ActorId affiliation2 = new ActorId();
        affiliation2.setId(4L);
        affiliations.add(affiliation2);
        actor.setAffiliations(affiliations);
        actor.setExternalIds(List.of(
                new ActorExternalIdCore(new ActorSourceId("ORCID"), "0000-0000-0000-1234"),
                new ActorExternalIdCore(new ActorSourceId("Wikidata"), "q42")
        ));

        String payload = TestJsonMapper.serializingObjectMapper().writeValueAsString(actor);
        log.debug("JSON: " + payload);

        String jsonResponse = mvc.perform(post("/api/actors")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        Long actorId = TestJsonMapper.serializingObjectMapper().readValue(jsonResponse, Actor.class).getId();

        mvc.perform(delete("/api/actors/{id}", actorId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk());
    }

    @Test
    void shouldCreateActorWithExternalIdsInUse() throws Exception {
        ActorCore actor = new ActorCore();
        actor.setName("Test actor");
        actor.setEmail("test@example.org");
        actor.setAffiliations(List.of(new ActorId(4L)));
        actor.setExternalIds(List.of(
                new ActorExternalIdCore(new ActorSourceId("ORCID"), "0000-0000-0000-1234"),
                new ActorExternalIdCore(new ActorSourceId("Wikidata"), "q42")
        ));

        String payload = mapper.writeValueAsString(actor);

        String actorJson = mvc.perform(
                        post("/api/actors")
                                .content(payload)
                                .contentType(MediaType.APPLICATION_JSON)
                                .header("Authorization", CONTRIBUTOR_JWT)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("id", notNullValue()))
                .andExpect(jsonPath("name", is("Test actor")))
                .andExpect(jsonPath("externalIds", hasSize(2)))
                .andExpect(jsonPath("externalIds[0].identifierService.code", is("ORCID")))
                .andExpect(jsonPath("externalIds[0].identifierService.label", is("ORCID")))
                .andExpect(jsonPath("externalIds[0].identifierService.urlTemplate", is("https://orcid.org/{source-actor-id}")))
                .andExpect(jsonPath("externalIds[0].identifier", is("0000-0000-0000-1234")))
                .andExpect(jsonPath("externalIds[1].identifierService.code", is("Wikidata")))
                .andExpect(jsonPath("externalIds[1].identifierService.label", is("Wikidata")))
                .andExpect(jsonPath("externalIds[1].identifierService.urlTemplate", is("https://www.wikidata.org/wiki/{source-actor-id}")))
                .andExpect(jsonPath("externalIds[1].identifier", is("q42")))
                .andExpect(jsonPath("affiliations", hasSize(1)))
                .andExpect(jsonPath("affiliations[0].name", is("CESSDA")))
                .andExpect(jsonPath("affiliations[0].email", is("cessda@cessda.eu")))
                .andReturn().getResponse().getContentAsString();

        ActorDto actorDto = mapper.readValue(actorJson, ActorDto.class);

        mvc.perform(get("/api/actors/{actorId}", actorDto.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("id", is(actorDto.getId().intValue())))
                .andExpect(jsonPath("name", is("Test actor")))
                .andExpect(jsonPath("externalIds", hasSize(2)))
                .andExpect(jsonPath("externalIds[0].identifierService.code", is("ORCID")))
                .andExpect(jsonPath("externalIds[0].identifierService.label", is("ORCID")))
                .andExpect(jsonPath("externalIds[0].identifierService.urlTemplate", is("https://orcid.org/{source-actor-id}")))
                .andExpect(jsonPath("externalIds[0].identifier", is("0000-0000-0000-1234")))
                .andExpect(jsonPath("externalIds[1].identifierService.code", is("Wikidata")))
                .andExpect(jsonPath("externalIds[1].identifierService.label", is("Wikidata")))
                .andExpect(jsonPath("externalIds[1].identifierService.urlTemplate", is("https://www.wikidata.org/wiki/{source-actor-id}")))
                .andExpect(jsonPath("externalIds[1].identifier", is("q42")))
                .andExpect(jsonPath("affiliations", hasSize(1)))
                .andExpect(jsonPath("affiliations[0].name", is("CESSDA")))
                .andExpect(jsonPath("affiliations[0].email", is("cessda@cessda.eu")));

        ActorCore actor2 = new ActorCore();
        actor2.setName("Test actor 2");
        actor2.setEmail("test2@example.org");
        actor2.setAffiliations(List.of(new ActorId(4L)));
        actor2.setExternalIds(List.of(
                new ActorExternalIdCore(new ActorSourceId("ORCID"), "0000-0000-0000-1111")
        ));

        String payload2 = mapper.writeValueAsString(actor2);

        String actorJson2 = mvc.perform(
                        post("/api/actors")
                                .content(payload2)
                                .contentType(MediaType.APPLICATION_JSON)
                                .header("Authorization", CONTRIBUTOR_JWT)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("id", notNullValue()))
                .andExpect(jsonPath("name", is(actor2.getName())))
                .andExpect(jsonPath("externalIds", hasSize(1)))
                .andExpect(jsonPath("externalIds[0].identifierService.code", is("ORCID")))
                .andExpect(jsonPath("externalIds[0].identifierService.label", is("ORCID")))
                .andExpect(jsonPath("externalIds[0].identifierService.urlTemplate", is("https://orcid.org/{source-actor-id}")))
                .andExpect(jsonPath("externalIds[0].identifier", is("0000-0000-0000-1111")))
                .andExpect(jsonPath("affiliations", hasSize(1)))
                .andExpect(jsonPath("affiliations[0].name", is("CESSDA")))
                .andExpect(jsonPath("affiliations[0].email", is("cessda@cessda.eu")))
                .andReturn().getResponse().getContentAsString();

    }


    @Test
    void shouldMergeActorsWithAffiliationsAndExternalIds() throws Exception {

        ActorCore actor = new ActorCore();
        actor.setName("Actor test 1");
        actor.setEmail("test@example.org");
        actor.setAffiliations(List.of(new ActorId(1L), new ActorId(4L)));
        actor.setExternalIds(List.of(
                new ActorExternalIdCore(new ActorSourceId("ORCID"), "0000-0000-0000-1234"),
                new ActorExternalIdCore(new ActorSourceId("Wikidata"), "q42")
        ));

        String payload = TestJsonMapper.serializingObjectMapper().writeValueAsString(actor);
        log.debug("JSON: " + payload);

        String jsonResponse = mvc.perform(post("/api/actors")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        Long actorId = TestJsonMapper.serializingObjectMapper().readValue(jsonResponse, Actor.class).getId();


        ActorCore actor2 = new ActorCore();
        actor2.setName("Actor test 2");
        actor2.setEmail("test2@example.org");
        actor2.setAffiliations(List.of(new ActorId(2L), new ActorId(3L)));
        actor2.setExternalIds(List.of(
                new ActorExternalIdCore(new ActorSourceId("DBLP"), "DBLP")
        ));

        String payloadSecond = TestJsonMapper.serializingObjectMapper().writeValueAsString(actor2);
        log.debug("JSON: " + payloadSecond);

        String jsonResponseSecond = mvc.perform(post("/api/actors")
                        .content(payloadSecond)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        Long actorIdSecond = TestJsonMapper.serializingObjectMapper().readValue(jsonResponseSecond, Actor.class).getId();

        String result = mvc.perform(post("/api/actors/{id}/merge", actorId)
                        .param("with", String.valueOf(actorIdSecond.intValue()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("id", is(actorId.intValue())))
                .andExpect(jsonPath("name", is(actor.getName())))
                .andExpect(jsonPath("email", is(actor.getEmail())))
                .andExpect(jsonPath("externalIds", hasSize(3)))
                .andExpect(jsonPath("affiliations", hasSize(4)))
                .andExpect(jsonPath("affiliations[0].name", is("Austrian Academy of Sciences")))
                .andExpect(jsonPath("affiliations[0].website", is("https://www.oeaw.ac.at/")))
                .andReturn().getResponse().getContentAsString();

    }

    @Test
    void shouldMergeActorsWithDuplicatedAffiliationsAndExternalIds() throws Exception {

        ActorCore actor = new ActorCore();
        actor.setName("Actor test 1");
        actor.setEmail("test@example.org");
        actor.setAffiliations(List.of(new ActorId(1L), new ActorId(4L)));
        actor.setExternalIds(List.of(
                new ActorExternalIdCore(new ActorSourceId("ORCID"), "0000-0000-0000-1234"),
                new ActorExternalIdCore(new ActorSourceId("Wikidata"), "q42")
        ));

        String payload = TestJsonMapper.serializingObjectMapper().writeValueAsString(actor);
        log.debug("JSON: " + payload);

        String jsonResponse = mvc.perform(post("/api/actors")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        Long actorId = TestJsonMapper.serializingObjectMapper().readValue(jsonResponse, Actor.class).getId();


        ActorCore actor2 = new ActorCore();
        actor2.setName("Actor test 2");
        actor2.setEmail("test2@example.org");
        actor2.setAffiliations(List.of(new ActorId(2L), actor.getAffiliations().get(1)));
        actor2.setExternalIds(List.of(
                new ActorExternalIdCore(new ActorSourceId("ORCID"), "0000-0000-0000-1234"),
                new ActorExternalIdCore(new ActorSourceId("DBLP"), "DBLP")
        ));

        String payloadSecond = TestJsonMapper.serializingObjectMapper().writeValueAsString(actor2);
        log.debug("JSON: " + payloadSecond);

        String jsonResponseSecond = mvc.perform(post("/api/actors")
                        .content(payloadSecond)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        Long actorIdSecond = TestJsonMapper.serializingObjectMapper().readValue(jsonResponseSecond, Actor.class).getId();

        String result = mvc.perform(post("/api/actors/{id}/merge", actorId)
                        .param("with", String.valueOf(actorIdSecond.intValue()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("id", is(actorId.intValue())))
                .andExpect(jsonPath("name", is(actor.getName())))
                .andExpect(jsonPath("email", is(actor.getEmail())))
                .andExpect(jsonPath("externalIds", hasSize(3)))
                .andExpect(jsonPath("affiliations", hasSize(3)))
                .andExpect(jsonPath("affiliations[0].name", is("Austrian Academy of Sciences")))
                .andExpect(jsonPath("affiliations[0].website", is("https://www.oeaw.ac.at/")))
                .andReturn().getResponse().getContentAsString();

    }

    @Test
    void shouldMergeActorsWithoutAffiliationsAndExternalIds() throws Exception {

        ActorCore actor = new ActorCore();
        actor.setName("Actor test 1");
        actor.setEmail("test@example.org");

        String payload = TestJsonMapper.serializingObjectMapper().writeValueAsString(actor);
        log.debug("JSON: " + payload);

        String jsonResponse = mvc.perform(post("/api/actors")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        Long actorId = TestJsonMapper.serializingObjectMapper().readValue(jsonResponse, Actor.class).getId();

        ActorCore actor2 = new ActorCore();
        actor2.setName("Actor test 2");
        actor2.setEmail("test2@example.org");

        String payloadSecond = TestJsonMapper.serializingObjectMapper().writeValueAsString(actor2);
        log.debug("JSON: " + payloadSecond);

        String jsonResponseSecond = mvc.perform(post("/api/actors")
                        .content(payloadSecond)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        Long actorIdSecond = TestJsonMapper.serializingObjectMapper().readValue(jsonResponseSecond, Actor.class).getId();

        String result = mvc.perform(post("/api/actors/{id}/merge", actorId)
                        .param("with", String.valueOf(actorIdSecond.intValue()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("id", is(actorId.intValue())))
                .andExpect(jsonPath("name", is(actor.getName())))
                .andExpect(jsonPath("email", is(actor.getEmail())))
                .andExpect(jsonPath("externalIds", hasSize(0)))
                .andExpect(jsonPath("affiliations", hasSize(0)))
                .andReturn().getResponse().getContentAsString();

    }

    @Test
    void shouldReturnMergedHistory() throws Exception {

        ActorCore actor = new ActorCore();
        actor.setName("Actor test 1");
        actor.setEmail("test@example.org");
        actor.setAffiliations(List.of(new ActorId(1L), new ActorId(4L)));
        actor.setExternalIds(List.of(
                new ActorExternalIdCore(new ActorSourceId("ORCID"), "0000-0000-0000-1234"),
                new ActorExternalIdCore(new ActorSourceId("Wikidata"), "q42")
        ));

        String payload = TestJsonMapper.serializingObjectMapper().writeValueAsString(actor);
        log.debug("JSON: " + payload);

        String jsonResponse = mvc.perform(post("/api/actors")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        Long actorId = TestJsonMapper.serializingObjectMapper().readValue(jsonResponse, Actor.class).getId();


        ActorCore actor2 = new ActorCore();
        actor2.setName("Actor test 2");
        actor2.setEmail("test2@example.org");
        actor2.setAffiliations(List.of(new ActorId(2L), actor.getAffiliations().get(1)));
        actor2.setExternalIds(List.of(
                new ActorExternalIdCore(new ActorSourceId("ORCID"), "0000-0000-0000-1234"),
                new ActorExternalIdCore(new ActorSourceId("DBLP"), "DBLP")
        ));

        String payloadSecond = TestJsonMapper.serializingObjectMapper().writeValueAsString(actor2);
        log.debug("JSON: " + payloadSecond);

        String jsonResponseSecond = mvc.perform(post("/api/actors")
                        .content(payloadSecond)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        Long actorIdSecond = TestJsonMapper.serializingObjectMapper().readValue(jsonResponseSecond, Actor.class).getId();

        String result = mvc.perform(post("/api/actors/{id}/merge", actorId)
                        .param("with", String.valueOf(actorIdSecond.intValue()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("id", is(actorId.intValue())))
                .andExpect(jsonPath("name", is(actor.getName())))
                .andExpect(jsonPath("email", is(actor.getEmail())))
                .andExpect(jsonPath("externalIds", hasSize(3)))
                .andExpect(jsonPath("affiliations", hasSize(3)))
                .andExpect(jsonPath("affiliations[0].name", is("Austrian Academy of Sciences")))
                .andExpect(jsonPath("affiliations[0].website", is("https://www.oeaw.ac.at/")))
                .andReturn().getResponse().getContentAsString();


        String resultHistory = mvc.perform(get("/api/actors/{id}/history", actorId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is(notNullValue())))
                .andExpect(jsonPath("$[0].actor.name", is(actor.getName())))
                .andExpect(jsonPath("$[0].actor.email", is(actor.getEmail())))
                .andExpect(jsonPath("$[0].history", containsString("id\": " + actorIdSecond.intValue() + ",\n  \"name\": \"Actor test 2\",")))
                .andExpect(jsonPath("$[0].dateCreated", is(notNullValue())))
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void shouldMergeThreeActors() throws Exception {

        ActorCore actor = new ActorCore();
        actor.setName("Actor test 1");
        actor.setEmail("test@example.org");
        actor.setAffiliations(List.of(new ActorId(1L), new ActorId(4L)));
        actor.setExternalIds(List.of(
                new ActorExternalIdCore(new ActorSourceId("ORCID"), "0000-0000-0000-1234"),
                new ActorExternalIdCore(new ActorSourceId("Wikidata"), "q42")
        ));

        String payload = TestJsonMapper.serializingObjectMapper().writeValueAsString(actor);
        log.debug("JSON: " + payload);

        String jsonResponse = mvc.perform(post("/api/actors")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        Long actorId = TestJsonMapper.serializingObjectMapper().readValue(jsonResponse, Actor.class).getId();


        ActorCore actor2 = new ActorCore();
        actor2.setName("Actor test 2");
        actor2.setEmail("test2@example.org");
        actor2.setAffiliations(List.of(new ActorId(2L), actor.getAffiliations().get(1)));
        actor2.setExternalIds(List.of(
                new ActorExternalIdCore(new ActorSourceId("ORCID"), "0000-0000-0000-1234"),
                new ActorExternalIdCore(new ActorSourceId("DBLP"), "DBLP")
        ));

        String payloadSecond = TestJsonMapper.serializingObjectMapper().writeValueAsString(actor2);
        log.debug("JSON: " + payloadSecond);

        String jsonResponseSecond = mvc.perform(post("/api/actors")
                        .content(payloadSecond)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        Long actorIdSecond = TestJsonMapper.serializingObjectMapper().readValue(jsonResponseSecond, Actor.class).getId();


        ActorCore actor3 = new ActorCore();
        actor3.setName("Actor test 3");
        actor3.setEmail("test3@example.org");
        actor3.setAffiliations(List.of(new ActorId(3L), actor.getAffiliations().get(0)));
        actor3.setExternalIds(List.of(
                new ActorExternalIdCore(new ActorSourceId("ORCID"), "0000-0000-0000-1234"),
                new ActorExternalIdCore(new ActorSourceId("DBLP"), "DBLP")
        ));

        String payloadThird = TestJsonMapper.serializingObjectMapper().writeValueAsString(actor3);
        log.debug("JSON: " + payloadThird);

        String jsonResponseThird = mvc.perform(post("/api/actors")
                        .content(payloadThird)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        Long actorIdThird = TestJsonMapper.serializingObjectMapper().readValue(jsonResponseThird, Actor.class).getId();


        String result = mvc.perform(post("/api/actors/{id}/merge", actorId)
                        .param("with", String.valueOf(actorIdSecond.intValue()), String.valueOf(actorIdThird.intValue()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("id", is(actorId.intValue())))
                .andExpect(jsonPath("name", is(actor.getName())))
                .andExpect(jsonPath("email", is(actor.getEmail())))
                .andExpect(jsonPath("externalIds", hasSize(3)))
                .andExpect(jsonPath("affiliations", hasSize(4)))
                .andExpect(jsonPath("affiliations[0].name", is("Austrian Academy of Sciences")))
                .andExpect(jsonPath("affiliations[0].website", is("https://www.oeaw.ac.at/")))
                .andReturn().getResponse().getContentAsString();

        String resultHistory = mvc.perform(get("/api/actors/{id}/history", actorId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", ADMINISTRATOR_JWT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id", is(notNullValue())))
                .andExpect(jsonPath("$[0].actor.name", is(actor.getName())))
                .andExpect(jsonPath("$[0].actor.email", is(actor.getEmail())))
                .andExpect(jsonPath("$[0].history", containsString("id\": " + actorIdSecond.intValue() + ",\n  \"name\": \"Actor test 2\",")))
                .andExpect(jsonPath("$[0].dateCreated", is(notNullValue())))
                .andExpect(jsonPath("$[1].id", is(notNullValue())))
                .andExpect(jsonPath("$[1].actor.name", is(actor.getName())))
                .andExpect(jsonPath("$[1].actor.email", is(actor.getEmail())))
                .andExpect(jsonPath("$[1].history", containsString("id\": " + actorIdThird.intValue() + ",\n  \"name\": \"Actor test 3\",")))
                .andExpect(jsonPath("$[1].dateCreated", is(notNullValue())))
                .andReturn().getResponse().getContentAsString();

    }
}

