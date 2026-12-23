package edu.sst.peertutoringexchange;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import edu.sst.peertutoringexchange.repository.TutoringOfferRepository;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** The full application on in-memory H2, emptied before each test. */
@SpringBootTest
@AutoConfigureMockMvc
abstract class ApiTestSupport {

    static final String ASHA = """
            {"name":"Asha Rao","email":"asha@example.test","bio":"Teaches Java to beginners","subjectTags":["java"]}""";
    static final String BEN = """
            {"name":"Ben Lee","email":"ben@example.test","bio":"Teaches algebra","subjectTags":["maths"]}""";

    @Autowired
    MockMvc mvc;
    @Autowired
    TutoringOfferRepository offers;
    @Autowired
    TutorProfileRepository profiles;

    @BeforeEach
    void clearDatabase() {
        offers.deleteAll();
        profiles.deleteAll();
    }

    int createProfile(String body) throws Exception {
        return idOf(send(post("/api/profiles"), body).andExpect(status().isCreated()));
    }

    int createOffer(int ownerId) throws Exception {
        return idOf(send(post("/api/listings"), """
                {"title":"Java collections practice","description":"Beginner exercises on lists and maps",
                 "topicTags":["collections"],"ownerId":%d}""".formatted(ownerId)).andExpect(status().isCreated()));
    }

    ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(body));
    }

    static int idOf(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }
}
