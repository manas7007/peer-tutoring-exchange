package edu.sst.peertutoringexchange;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** Field rules, parameter rules, and the shape of error responses. */
class ValidationApiTests extends ApiTestSupport {

    private static final String LONG_TAG = "\"" + "x".repeat(41) + "\"";
    private static final String ELEVEN_TAGS = "[\"a\",\"b\",\"c\",\"d\",\"e\",\"f\",\"g\",\"h\",\"i\",\"j\",\"k\"]";

    /** Every rule is checked on POST, PUT and PATCH, and nothing may be stored. */
    @Test
    void profileFieldRules() throws Exception {
        int id = createProfile(ASHA);
        String before = read("/api/profiles/" + id);
        String[][] invalid = {
                {"name", "null"}, {"name", "\"   \""}, {"name", "\" x \""}, {"name", text(101)},
                {"email", "null"}, {"email", "\"\""}, {"email", "\"not-an-email\""},
                {"email", "\"a@" + "b".repeat(60) + ("." + "c".repeat(60)).repeat(4) + "\""},
                {"bio", "null"}, {"bio", "\"  1234  \""}, {"bio", text(1001)},
                {"subjectTags", "null"}, {"subjectTags", ELEVEN_TAGS},
                {"subjectTags[0]", "[null]"}, {"subjectTags[0]", "[\" \"]"}, {"subjectTags[0]", "[" + LONG_TAG + "]"}};
        for (String[] rule : invalid) {
            String field = rule[0].replace("[0]", "");
            String full = withField(field, rule[1], "name", "\"Ben Lee\"", "email", "\"ben@example.test\"",
                    "bio", "\"Teaches algebra\"", "subjectTags", "[]");
            String partial = "{\"" + field + "\":" + rule[1] + "}";
            expectFieldError(send(post("/api/profiles"), full), rule[0]);
            expectFieldError(send(put("/api/profiles/{id}", id), full), rule[0]);
            expectFieldError(send(patch("/api/profiles/{id}", id), partial), rule[0]);
        }
        assertThat(profiles.count()).isEqualTo(1);
        assertThat(read("/api/profiles/" + id)).isEqualTo(before);
    }

    @Test
    void offerFieldRules() throws Exception {
        int owner = createProfile(ASHA);
        int id = createOffer(owner);
        String before = read("/api/listings/" + id);
        String[][] invalid = {
                {"title", "null"}, {"title", "\" \""}, {"title", "\"x\""}, {"title", text(101)},
                {"description", "null"}, {"description", "\" 1234 \""}, {"description", text(1001)},
                {"topicTags", "null"}, {"topicTags", ELEVEN_TAGS},
                {"topicTags[0]", "[null]"}, {"topicTags[0]", "[\"\"]"}, {"topicTags[0]", "[" + LONG_TAG + "]"},
                {"ownerId", "null"}, {"ownerId", "0"}, {"ownerId", "-1"}};
        for (String[] rule : invalid) {
            String field = rule[0].replace("[0]", "");
            String full = withField(field, rule[1], "title", "\"Algebra\"", "description", "\"For beginners\"",
                    "topicTags", "[]", "ownerId", String.valueOf(owner));
            String partial = "{\"" + field + "\":" + rule[1] + "}";
            expectFieldError(send(post("/api/listings"), full), rule[0]);
            expectFieldError(send(put("/api/listings/{id}", id), full), rule[0]);
            expectFieldError(send(patch("/api/listings/{id}", id), partial), rule[0]);
        }
        assertThat(offers.count()).isEqualTo(1);
        assertThat(read("/api/listings/" + id)).isEqualTo(before);
    }

    @Test
    void missingFieldsAreAllReported() throws Exception {
        send(post("/api/profiles"), "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.keys()", containsInAnyOrder("name", "email", "bio", "subjectTags")));
        send(post("/api/listings"), "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.keys()", containsInAnyOrder("title", "description", "topicTags", "ownerId")));
    }

    @Test
    void lengthLimitsApplyAfterTrimming() throws Exception {
        String pad = "   ";
        send(post("/api/profiles"), "{\"name\":\"" + pad + "x".repeat(100) + pad + "\",\"email\":\" Asha@Example.test \","
                + "\"bio\":\"" + pad + "y".repeat(1000) + pad + "\",\"subjectTags\":[\"" + pad + "z".repeat(40) + pad + "\"]}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("x".repeat(100)))
                .andExpect(jsonPath("$.email").value("asha@example.test"))
                .andExpect(jsonPath("$.subjectTags[0]").value("z".repeat(40)));
        send(post("/api/profiles"), "{\"name\":\"Al\",\"email\":\"al@example.test\",\"bio\":\"Maths\",\"subjectTags\":[]}")
                .andExpect(status().isCreated());
        mvc.perform(get("/api/profiles/search").param("tag", pad + "Z".repeat(40) + pad))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(1)));
    }

    @Test
    void emptyPatchChangesNothing() throws Exception {
        int tutor = createProfile(ASHA);
        int offer = createOffer(tutor);
        String profileBefore = read("/api/profiles/" + tutor);
        String offerBefore = read("/api/listings/" + offer);
        send(patch("/api/profiles/{id}", tutor), "{}").andExpect(status().isOk());
        send(patch("/api/listings/{id}", offer), "{}").andExpect(status().isOk());
        assertThat(read("/api/profiles/" + tutor)).isEqualTo(profileBefore);
        assertThat(read("/api/listings/" + offer)).isEqualTo(offerBefore);
    }

    @ParameterizedTest
    @CsvSource({
            "/api/profiles/0, id", "/api/profiles/-1, id", "/api/profiles/abc, id", "/api/listings/0, id",
            "/api/listings/99999999999999999999, id", "/api/listings/by-owner/0, ownerId",
            "/api/listings/by-owner/abc, ownerId", "/api/listings/by-owner/1?size=0, size",
            "/api/profiles?page=-1, page", "/api/profiles?size=0, size", "/api/profiles?size=101, size",
            "/api/profiles?page=x, page", "/api/listings?page=-1, page", "/api/listings?size=101, size",
            "/api/listings?size=1.5, size", "/api/profiles/search, tag", "/api/profiles/search?tag=, tag",
            "/api/profiles/search?tag=%20%20, tag", "/api/listings/search, tag", "/api/listings/search?tag=%20, tag",
            "/api/listings/search?tag=12345678901234567890123456789012345678901, tag",
            "/api/listings/search?tag=java&page=-1, page", "/api/profiles/search?tag=java&size=101, size"})
    void invalidParametersNameTheParameter(String url, String parameter) throws Exception {
        expectFieldError(mvc.perform(get(java.net.URI.create(url))), parameter);
    }

    @Test
    void invalidIdAndBodyAreReportedTogether() throws Exception {
        send(put("/api/profiles/0"), "{\"name\":\"x\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.keys()", containsInAnyOrder("id", "name", "email", "bio", "subjectTags")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "null", "{", "not json", "[]", "\"text\""})
    void malformedBodiesAreRejected(String body) throws Exception {
        for (var request : new org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder[] {
                post("/api/profiles"), put("/api/profiles/1"), patch("/api/profiles/1"), patch("/api/listings/1")}) {
            send(request, body).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.keys()", containsInAnyOrder("status", "message", "path", "errors")))
                    .andExpect(jsonPath("$.errors", aMapWithSize(0)));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"abc\"", "1.5", "{}"})
    void wronglyTypedBodyValuesNameTheField(String ownerId) throws Exception {
        expectFieldError(send(patch("/api/listings/1"), "{\"ownerId\":" + ownerId + "}"), "ownerId");
    }

    @Test
    void nulCharacterIsRejectedByTheService() throws Exception {
        send(post("/api/profiles"), ASHA.replace("Asha", "As\\u0000ha")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("name must not contain the NUL character"));
        mvc.perform(get("/api/profiles/search").param("tag", "ja\0va")).andExpect(status().isBadRequest());
    }

    @Test
    void notFoundAndConflictUseTheErrorShape() throws Exception {
        createProfile(ASHA);
        mvc.perform(get("/api/listings/999")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Tutoring offer not found with id 999"))
                .andExpect(jsonPath("$.path").value("/api/listings/999"))
                .andExpect(jsonPath("$.errors", aMapWithSize(0)));
        send(post("/api/profiles"), ASHA).andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409)).andExpect(jsonPath("$.errors", aMapWithSize(0)));
    }

    @Test
    void frameworkErrorsKeepTheirStatus() throws Exception {
        mvc.perform(delete("/api/profiles")).andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow")).andExpect(jsonPath("$.status").value(405));
        mvc.perform(post("/api/profiles").contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType()).andExpect(jsonPath("$.status").value(415));
        mvc.perform(get("/api/profiles").accept(MediaType.APPLICATION_PDF))
                .andExpect(status().isNotAcceptable()).andExpect(jsonPath("$.status").value(406));
        mvc.perform(get("/api/unknown")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    private static void expectFieldError(ResultActions result, String field) throws Exception {
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.keys()", containsInAnyOrder("status", "message", "path", "errors")))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.keys()", hasItem(field)))
                .andExpect(jsonPath("$.errors", aMapWithSize(1)));
    }

    private String read(String url) throws Exception {
        return mvc.perform(get(url)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private static String text(int length) {
        return "\"" + "x".repeat(length) + "\"";
    }

    /** Builds a JSON object from name and value pairs, with one of the values replaced. */
    private static String withField(String field, String value, String... pairs) {
        StringBuilder json = new StringBuilder("{");
        for (int i = 0; i < pairs.length; i += 2) {
            json.append(i == 0 ? "" : ",").append('"').append(pairs[i]).append("\":")
                    .append(pairs[i].equals(field) ? value : pairs[i + 1]);
        }
        return json.append('}').toString();
    }
}
