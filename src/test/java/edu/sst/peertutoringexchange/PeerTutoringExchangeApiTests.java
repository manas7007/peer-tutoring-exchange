package edu.sst.peertutoringexchange;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import edu.sst.peertutoringexchange.repository.TutoringOfferRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Runs requests through the real controllers, services and repositories, using in-memory H2. */
@SpringBootTest
@AutoConfigureMockMvc
class PeerTutoringExchangeApiTests {

    private static final String ASHA = """
            {"name":"Asha Rao","email":"asha@example.test","bio":"Teaches Java to beginners","subjectTags":["java"]}""";
    private static final String BEN = """
            {"name":"Ben Lee","email":"ben@example.test","bio":"Teaches algebra","subjectTags":["maths"]}""";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private TutoringOfferRepository offers;
    @Autowired
    private TutorProfileRepository profiles;

    @BeforeEach
    void clearDatabase() {
        offers.deleteAll();
        profiles.deleteAll();
    }

    @Test
    void sampleWalkthrough() throws Exception {
        int tutor = createProfile(ASHA);
        int offer = createOffer(tutor);

        mvc.perform(get("/api/profiles/search").param("tag", "java")).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", contains(tutor)));
        mvc.perform(get("/api/listings/search").param("tag", "collections")).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", contains(offer)));
        mvc.perform(get("/api/listings/by-owner/{id}", tutor)).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", contains("Java collections practice")));
    }

    @Test
    void responsesContainOnlyDtoFields() throws Exception {
        int tutor = createProfile(ASHA);
        int offer = createOffer(tutor);

        mvc.perform(get("/api/profiles/{id}", tutor)).andExpect(status().isOk())
                .andExpect(jsonPath("$.keys()", containsInAnyOrder("id", "name", "email", "bio", "subjectTags")));
        mvc.perform(get("/api/listings/{id}", offer)).andExpect(status().isOk())
                .andExpect(jsonPath("$.keys()", containsInAnyOrder("id", "title", "description", "topicTags", "ownerId")))
                .andExpect(jsonPath("$.ownerId").value(tutor));
    }

    @Test
    void listsAreEmptyThenOrderedById() throws Exception {
        mvc.perform(get("/api/profiles")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/listings")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));

        int asha = createProfile(ASHA);
        int ben = createProfile(BEN);
        int first = createOffer(asha);
        int second = createOffer(ben);
        mvc.perform(get("/api/profiles")).andExpect(jsonPath("$[*].id", contains(asha, ben)));
        mvc.perform(get("/api/listings")).andExpect(jsonPath("$[*].id", contains(first, second)));
    }

    @Test
    void replaceProfileSetsEveryFieldAndKeepsId() throws Exception {
        int id = createProfile(ASHA);
        send(put("/api/profiles/{id}", id), """
                {"id":999,"name":"Asha R","email":"asha.r@example.test","bio":"New bio","subjectTags":[]}""")
                .andExpect(status().isOk());

        mvc.perform(get("/api/profiles/{id}", id))
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Asha R"))
                .andExpect(jsonPath("$.email").value("asha.r@example.test"))
                .andExpect(jsonPath("$.bio").value("New bio"))
                .andExpect(jsonPath("$.subjectTags", hasSize(0)));
    }

    @Test
    void replaceOfferSetsEveryFieldAndKeepsId() throws Exception {
        int id = createOffer(createProfile(ASHA));
        int ben = createProfile(BEN);
        send(put("/api/listings/{id}", id), """
                {"title":"Algebra","description":"Intermediate","topicTags":["maths"],"ownerId":%d}""".formatted(ben))
                .andExpect(status().isOk());

        mvc.perform(get("/api/listings/{id}", id))
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.title").value("Algebra"))
                .andExpect(jsonPath("$.description").value("Intermediate"))
                .andExpect(jsonPath("$.topicTags", contains("maths")))
                .andExpect(jsonPath("$.ownerId").value(ben));
    }

    @Test
    void putRequiresTheFullState() throws Exception {
        int tutor = createProfile(ASHA);
        int offer = createOffer(tutor);
        send(put("/api/profiles/{id}", tutor), "{\"name\":\"Only name\"}").andExpect(status().isBadRequest());
        send(put("/api/listings/{id}", offer), "{\"title\":\"Only title\"}").andExpect(status().isBadRequest());
    }

    @Test
    void patchProfileChangesOnlySuppliedFields() throws Exception {
        int id = createProfile(ASHA);
        send(patch("/api/profiles/{id}", id), "{\"bio\":\"Patched\",\"name\":null}").andExpect(status().isOk());

        mvc.perform(get("/api/profiles/{id}", id))
                .andExpect(jsonPath("$.bio").value("Patched"))
                .andExpect(jsonPath("$.name").value("Asha Rao"))
                .andExpect(jsonPath("$.email").value("asha@example.test"))
                .andExpect(jsonPath("$.subjectTags", contains("java")));
    }

    @Test
    void patchOfferChangesOnlySuppliedFields() throws Exception {
        int tutor = createProfile(ASHA);
        int id = createOffer(tutor);
        send(patch("/api/listings/{id}", id), "{\"topicTags\":[\"lists\",\"maps\"],\"ownerId\":null}")
                .andExpect(status().isOk());

        mvc.perform(get("/api/listings/{id}", id))
                .andExpect(jsonPath("$.topicTags", contains("lists", "maps")))
                .andExpect(jsonPath("$.title").value("Java collections practice"))
                .andExpect(jsonPath("$.description").value("Beginner exercises on lists and maps"))
                .andExpect(jsonPath("$.ownerId").value(tutor));
    }

    @Test
    void patchRejectsBlankValuesAndClearsTagsWithEmptyList() throws Exception {
        int tutor = createProfile(ASHA);
        int offer = createOffer(tutor);
        send(patch("/api/profiles/{id}", tutor), "{\"name\":\"  \"}").andExpect(status().isBadRequest());
        send(patch("/api/listings/{id}", offer), "{\"title\":\"\"}").andExpect(status().isBadRequest());
        send(patch("/api/profiles/{id}", tutor), "{\"subjectTags\":[]}").andExpect(status().isOk())
                .andExpect(jsonPath("$.subjectTags", hasSize(0)));
    }

    @Test
    void tagSearchIgnoresCaseMatchesWholeTagsAndReturnsEachRecordOnce() throws Exception {
        int tutor = createProfile("""
                {"name":"Asha","email":"a@example.test","bio":"b","subjectTags":["Java"," JAVA ","JavaScript"]}""");
        int offer = createOffer(tutor);

        mvc.perform(get("/api/profiles/search").param("tag", "jAvA"))
                .andExpect(jsonPath("$[*].id", contains(tutor)))
                .andExpect(jsonPath("$[0].subjectTags", contains("Java", "JavaScript")));
        mvc.perform(get("/api/listings/search").param("tag", "COLLections"))
                .andExpect(jsonPath("$[*].id", contains(offer)));
        for (String noMatch : new String[] {"jav", "%", "script"}) {
            mvc.perform(get("/api/profiles/search").param("tag", noMatch))
                    .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
            mvc.perform(get("/api/listings/search").param("tag", noMatch))
                    .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        }
    }

    @Test
    void duplicateEmailIsAConflictWhateverItsCase() throws Exception {
        int asha = createProfile(ASHA);
        int ben = createProfile(BEN);
        send(post("/api/profiles"), ASHA.replace("asha@", "ASHA@")).andExpect(status().isConflict());
        send(put("/api/profiles/{id}", ben), ASHA).andExpect(status().isConflict());
        send(patch("/api/profiles/{id}", ben), "{\"email\":\"Asha@Example.test\"}").andExpect(status().isConflict());
        // Keeping your own email is not a conflict.
        send(put("/api/profiles/{id}", asha), ASHA).andExpect(status().isOk());
    }

    @Test
    void ownerLookupSeparatesUnknownOwnerFromOwnerWithoutOffers() throws Exception {
        int tutor = createProfile(ASHA);
        mvc.perform(get("/api/listings/by-owner/{id}", tutor)).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/listings/by-owner/999999")).andExpect(status().isNotFound());
    }

    @Test
    void missingRecordsAndOwnersAreNotFound() throws Exception {
        int offer = createOffer(createProfile(ASHA));
        String unknownOwner = "{\"title\":\"t\",\"description\":\"d\",\"topicTags\":[],\"ownerId\":999999}";

        mvc.perform(get("/api/profiles/999999")).andExpect(status().isNotFound());
        send(put("/api/profiles/999999"), BEN).andExpect(status().isNotFound());
        send(patch("/api/profiles/999999"), "{}").andExpect(status().isNotFound());
        mvc.perform(get("/api/listings/999999")).andExpect(status().isNotFound());
        send(patch("/api/listings/999999"), "{}").andExpect(status().isNotFound());
        send(post("/api/listings"), unknownOwner).andExpect(status().isNotFound());
        send(put("/api/listings/{id}", offer), unknownOwner).andExpect(status().isNotFound());
        send(patch("/api/listings/{id}", offer), "{\"ownerId\":999999}").andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "not json",
            "{\"name\":\"\",\"email\":\"x@example.test\",\"bio\":\"b\",\"subjectTags\":[]}",
            "{\"name\":\"n\",\"email\":\"not-an-email\",\"bio\":\"b\",\"subjectTags\":[]}",
            "{\"name\":\"n\",\"email\":\"x@example.test\",\"bio\":\"b\"}",
            "{\"name\":\"n\",\"email\":\"x@example.test\",\"bio\":\"b\",\"subjectTags\":[\" \"]}",
            "{\"name\":\"n\",\"email\":\"x@example.test\",\"bio\":\"b\",\"subjectTags\":[null]}"})
    void invalidProfilesAreRejected(String body) throws Exception {
        send(post("/api/profiles"), body).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"title\":\"t\",\"description\":\"d\",\"topicTags\":[]}",
            "{\"title\":\"t\",\"description\":\"d\",\"topicTags\":[],\"ownerId\":\"abc\"}",
            "{\"title\":\"t\",\"description\":\"d\",\"topicTags\":[],\"ownerId\":1.5}",
            "{\"title\":\"t\",\"description\":\" \",\"topicTags\":[],\"ownerId\":1}"})
    void invalidOffersAreRejected(String body) throws Exception {
        send(post("/api/listings"), body).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/profiles/abc", "/api/listings/abc", "/api/listings/by-owner/abc",
            "/api/profiles/search", "/api/listings/search", "/api/profiles/search?tag=", "/api/listings/search?tag="})
    void invalidUrlsAreRejected(String url) throws Exception {
        mvc.perform(get(url)).andExpect(status().isBadRequest());
    }

    private int createProfile(String body) throws Exception {
        return idOf(send(post("/api/profiles"), body).andExpect(status().isCreated()));
    }

    private int createOffer(int ownerId) throws Exception {
        return idOf(send(post("/api/listings"), """
                {"title":"Java collections practice","description":"Beginner exercises on lists and maps",
                 "topicTags":["collections"],"ownerId":%d}""".formatted(ownerId)).andExpect(status().isCreated()));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static int idOf(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }
}
