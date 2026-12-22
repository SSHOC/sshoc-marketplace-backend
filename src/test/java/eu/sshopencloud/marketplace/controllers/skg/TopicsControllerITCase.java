package eu.sshopencloud.marketplace.controllers.skg;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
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

import static org.hamcrest.Matchers.is;
import static org.hamcrest.collection.IsCollectionWithSize.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(SpringExtension.class)
@SpringBootTest()
@DirtiesContext
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.MethodName.class)
@Slf4j
@Transactional
class TopicsControllerITCase {

    @Autowired
    private MockMvc mvc;

    @Autowired
    protected ObjectMapper mapper;

    @Test
    void shouldReturnListOfPredefinedTopics() throws Exception {

        //when
        mvc.perform(get("/skg/topics")
                        .contentType(MediaType.APPLICATION_JSON))
                //then
                .andExpect(status().isOk())
                .andExpect(jsonPath("$['@context']", hasSize(3)))
                .andExpect(jsonPath("$['@context'][0]",
                        is("https://w3id.org/skg-if/context/skg-if.json")))
                .andExpect(jsonPath("$['@context'][1]",
                        is("https://w3id.org/skg-if/context/1.0.0/skg-if-api.json")))
                .andExpect(jsonPath("$['@context'][2]['@base']").exists())

                .andExpect(jsonPath("$['meta']['local_identifier']", is("https://marketplace-api.sshopencloud.eu/skg/topics?page=1&page_size=10")))
                .andExpect(jsonPath("$['meta']['entity_type']", is("search_result_page")))
                .andExpect(jsonPath("$['meta']['prev_page']").doesNotExist())
                .andExpect(jsonPath("$['meta']['last_page']").doesNotExist())
                .andExpect(jsonPath("$['meta']['part_of']['local_identifier']", is("https://marketplace-api.sshopencloud.eu/topics")))
                .andExpect(jsonPath("$['meta']['part_of']['entity_type']", is("search_result")))
                .andExpect(jsonPath("$['meta']['part_of']['total_items']", is(4)))
                .andExpect(jsonPath("$['meta']['part_of']['first_page']['local_identifier']", is("https://marketplace-api.sshopencloud.eu/skg/topics?page=1&page_size=10")))
                .andExpect(jsonPath("$['meta']['part_of']['first_page']['entity_type']", is("search_result_page")))
                .andExpect(jsonPath("$['meta']['part_of']['last_page']['local_identifier']", is("https://marketplace-api.sshopencloud.eu/skg/topics?page=1&page_size=10")))
                .andExpect(jsonPath("$['meta']['part_of']['last_page']['entity_type']", is("search_result_page")))

                .andExpect(jsonPath("$['@graph']", hasSize(4)))

                .andExpect(jsonPath("$['@graph'][0]['local_identifier']", is("https://marketplace-api.sshopencloud.eu/vocabularies/tadirah-activity/concepts/25")))
                .andExpect(jsonPath("$['@graph'][0]['entity_type']", is("topic")))
                .andExpect(jsonPath("$['@graph'][0]['identifiers']", hasSize(1)))
                .andExpect(jsonPath("$['@graph'][0]['identifiers'][0]['scheme']", is("url")))
                .andExpect(jsonPath("$['@graph'][0]['identifiers'][0]['value']", is("https://sshoc.poolparty.biz/Vocabularies/tadirah-activities/25")))

                .andExpect(jsonPath("$['@graph'][1]['local_identifier']", is("https://marketplace-api.sshopencloud.eu/vocabularies/tadirah-activity/concepts/7")))
                .andExpect(jsonPath("$['@graph'][1]['entity_type']", is("topic")))
                .andExpect(jsonPath("$['@graph'][1]['identifiers']", hasSize(1)))
                .andExpect(jsonPath("$['@graph'][1]['identifiers'][0]['scheme']", is("url")))
                .andExpect(jsonPath("$['@graph'][1]['identifiers'][0]['value']", is("https://sshoc.poolparty.biz/Vocabularies/tadirah-activities/7")))

                .andExpect(jsonPath("$['@graph'][2]['local_identifier']", is("https://marketplace-api.sshopencloud.eu/vocabularies/nemo-activity-type/concepts/ActivityType-Collecting")))
                .andExpect(jsonPath("$['@graph'][2]['entity_type']", is("topic")))
                .andExpect(jsonPath("$['@graph'][2]['identifiers']", hasSize(1)))
                .andExpect(jsonPath("$['@graph'][2]['identifiers'][0]['scheme']", is("url")))
                .andExpect(jsonPath("$['@graph'][2]['identifiers'][0]['value']", is("http://dcu.gr/ontologies/scholarlyontology/instances/ActivityType-Collecting")))

                .andExpect(jsonPath("$['@graph'][3]['local_identifier']", is("https://marketplace-api.sshopencloud.eu/vocabularies/nemo-activity-type/concepts/ActivityType-Seeking")))
                .andExpect(jsonPath("$['@graph'][3]['entity_type']", is("topic")))
                .andExpect(jsonPath("$['@graph'][3]['identifiers']", hasSize(1)))
                .andExpect(jsonPath("$['@graph'][3]['identifiers'][0]['scheme']", is("url")))
                .andExpect(jsonPath("$['@graph'][3]['identifiers'][0]['value']", is("http://dcu.gr/ontologies/scholarlyontology/instances/ActivityType-Seeking")));
    }

    @Test
    void shouldReturnFirstPageOfTopics() throws Exception {

        //when
        mvc.perform(get("/skg/topics")
                        .param("page", "1")
                        .param("page_size", "1")
                        .contentType(MediaType.APPLICATION_JSON))
                //then
                .andExpect(status().isOk())
                .andExpect(jsonPath("$['@context']", hasSize(3)))
                .andExpect(jsonPath("$['@context'][0]",
                        is("https://w3id.org/skg-if/context/skg-if.json")))
                .andExpect(jsonPath("$['@context'][1]",
                        is("https://w3id.org/skg-if/context/1.0.0/skg-if-api.json")))
                .andExpect(jsonPath("$['@context'][2]['@base']").exists())

                .andExpect(jsonPath("$['meta']['local_identifier']", is("https://marketplace-api.sshopencloud.eu/skg/topics?page=1&page_size=1")))
                .andExpect(jsonPath("$['meta']['entity_type']", is("search_result_page")))
                .andExpect(jsonPath("$['meta']['prev_page']").doesNotExist())
                .andExpect(jsonPath("$['meta']['last_page']").doesNotExist())
                .andExpect(jsonPath("$['meta']['part_of']['local_identifier']", is("https://marketplace-api.sshopencloud.eu/topics")))
                .andExpect(jsonPath("$['meta']['part_of']['entity_type']", is("search_result")))
                .andExpect(jsonPath("$['meta']['part_of']['total_items']", is(4)))
                .andExpect(jsonPath("$['meta']['part_of']['first_page']['local_identifier']", is("https://marketplace-api.sshopencloud.eu/skg/topics?page=1&page_size=1")))
                .andExpect(jsonPath("$['meta']['part_of']['first_page']['entity_type']", is("search_result_page")))
                .andExpect(jsonPath("$['meta']['part_of']['last_page']['local_identifier']", is("https://marketplace-api.sshopencloud.eu/skg/topics?page=4&page_size=1")))
                .andExpect(jsonPath("$['meta']['part_of']['last_page']['entity_type']", is("search_result_page")))

                .andExpect(jsonPath("$['@graph']", hasSize(1)))

                .andExpect(jsonPath("$['@graph'][0]['local_identifier']", is("https://marketplace-api.sshopencloud.eu/vocabularies/tadirah-activity/concepts/25")))
                .andExpect(jsonPath("$['@graph'][0]['entity_type']", is("topic")))
                .andExpect(jsonPath("$['@graph'][0]['identifiers']", hasSize(1)))
                .andExpect(jsonPath("$['@graph'][0]['identifiers'][0]['scheme']", is("url")))
                .andExpect(jsonPath("$['@graph'][0]['identifiers'][0]['value']", is("https://sshoc.poolparty.biz/Vocabularies/tadirah-activities/25")));
    }

    @Test
    void shouldReturnSecondPageOfTopics() throws Exception {

        //when
        mvc.perform(get("/skg/topics")
                        .param("page", "2")
                        .param("page_size", "1")
                        .contentType(MediaType.APPLICATION_JSON))
                //then
                .andExpect(status().isOk())
                .andExpect(jsonPath("$['@context']", hasSize(3)))
                .andExpect(jsonPath("$['@context'][0]",
                        is("https://w3id.org/skg-if/context/skg-if.json")))
                .andExpect(jsonPath("$['@context'][1]",
                        is("https://w3id.org/skg-if/context/1.0.0/skg-if-api.json")))
                .andExpect(jsonPath("$['@context'][2]['@base']").exists())

                .andExpect(jsonPath("$['meta']['local_identifier']", is("https://marketplace-api.sshopencloud.eu/skg/topics?page=2&page_size=1")))
                .andExpect(jsonPath("$['meta']['entity_type']", is("search_result_page")))
                .andExpect(jsonPath("$['meta']['prev_page']").exists())
                .andExpect(jsonPath("$['meta']['prev_page']['local_identifier']", is("https://marketplace-api.sshopencloud.eu/skg/topics?page=1&page_size=1")))

                .andExpect(jsonPath("$['meta']['last_page']").doesNotExist())
                .andExpect(jsonPath("$['meta']['part_of']['local_identifier']", is("https://marketplace-api.sshopencloud.eu/topics")))
                .andExpect(jsonPath("$['meta']['part_of']['entity_type']", is("search_result")))
                .andExpect(jsonPath("$['meta']['part_of']['total_items']", is(4)))
                .andExpect(jsonPath("$['meta']['part_of']['first_page']['local_identifier']", is("https://marketplace-api.sshopencloud.eu/skg/topics?page=1&page_size=1")))
                .andExpect(jsonPath("$['meta']['part_of']['first_page']['entity_type']", is("search_result_page")))
                .andExpect(jsonPath("$['meta']['part_of']['last_page']['local_identifier']", is("https://marketplace-api.sshopencloud.eu/skg/topics?page=4&page_size=1")))
                .andExpect(jsonPath("$['meta']['part_of']['last_page']['entity_type']", is("search_result_page")))

                .andExpect(jsonPath("$['@graph']", hasSize(1)))

                .andExpect(jsonPath("$['@graph'][0]['local_identifier']", is("https://marketplace-api.sshopencloud.eu/vocabularies/tadirah-activity/concepts/7")))
                .andExpect(jsonPath("$['@graph'][0]['entity_type']", is("topic")))
                .andExpect(jsonPath("$['@graph'][0]['identifiers']", hasSize(1)))
                .andExpect(jsonPath("$['@graph'][0]['identifiers'][0]['scheme']", is("url")))
                .andExpect(jsonPath("$['@graph'][0]['identifiers'][0]['value']", is("https://sshoc.poolparty.biz/Vocabularies/tadirah-activities/7")));
    }

    @Test
    void shouldReturnSelectedTopic() throws Exception {

        //when
        mvc.perform(get("/skg/topics/https://marketplace-api.sshopencloud.eu/vocabularies/tadirah-activity/concepts/7")
                        .contentType(MediaType.APPLICATION_JSON))
                //then
                .andExpect(status().isOk())
                .andExpect(jsonPath("$['@context']", hasSize(3)))
                .andExpect(jsonPath("$['@context'][0]",
                        is("https://w3id.org/skg-if/context/skg-if.json")))
                .andExpect(jsonPath("$['@context'][1]",
                        is("https://w3id.org/skg-if/context/1.0.0/skg-if-api.json")))
                .andExpect(jsonPath("$['@context'][2]['@base']").exists())

                .andExpect(jsonPath("$['meta']['local_identifier']", is("https://marketplace-api.sshopencloud.eu/vocabularies/tadirah-activity/concepts/7")))
                .andExpect(jsonPath("$['meta']['entity_type']", is("single_entity")))
                .andExpect(jsonPath("$['meta']['last_page']").doesNotExist())

                .andExpect(jsonPath("$['@graph']", hasSize(1)))
                .andExpect(jsonPath("$['@graph'][0]['local_identifier']", is("https://marketplace-api.sshopencloud.eu/vocabularies/tadirah-activity/concepts/7")))
                .andExpect(jsonPath("$['@graph'][0]['entity_type']", is("topic")))
                .andExpect(jsonPath("$['@graph'][0]['identifiers']", hasSize(1)))
                .andExpect(jsonPath("$['@graph'][0]['identifiers'][0]['scheme']", is("url")))
                .andExpect(jsonPath("$['@graph'][0]['identifiers'][0]['value']", is("https://sshoc.poolparty.biz/Vocabularies/tadirah-activities/7")));
    }

    @Test
    void shouldReturnErrorWhenPageSizeTooLarge() throws Exception {

        //when
        mvc.perform(get("/skg/topics")
                        .param("page", "1")
                        .param("page_size", "1000000")
                        .contentType(MediaType.APPLICATION_JSON))
                //then
                .andExpect(status().isBadRequest());
    }

}