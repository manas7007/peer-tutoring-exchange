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

import org.junit.jupiter.api.Test;

/** Runs requests through the real controllers, services and repositories. */
class PeerTutoringExchangeApiTests extends ApiTestSupport {

    @Test
    void sampleWalkthrough() throws Exception {
        int tutor = createProfile(ASHA);
        int offer = createOffer(tutor);

        mvc.perform(get("/api/profiles/search").param("tag", "java")).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", contains(tutor)));
        mvc.perform(get("/api/listings/search").param("tag", "collections")).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", contains(offer)));
        mvc.perform(get("/api/listings/by-owner/{id}", tutor)).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].title", contains("Java collections practice")));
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
        mvc.perform(get("/api/profiles")).andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(0)));
        mvc.perform(get("/api/listings")).andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(0)));

        int asha = createProfile(ASHA);
        int ben = createProfile(BEN);
        int first = createOffer(asha);
        int second = createOffer(ben);
        mvc.perform(get("/api/profiles")).andExpect(jsonPath("$.content[*].id", contains(asha, ben)));
        mvc.perform(get("/api/listings")).andExpect(jsonPath("$.content[*].id", contains(first, second)));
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
        send(patch("/api/profiles/{id}", id), "{\"bio\":\"Patched\"}").andExpect(status().isOk());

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
        send(patch("/api/listings/{id}", id), "{\"topicTags\":[\"lists\",\"maps\"]}")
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
                {"name":"Asha","email":"a@example.test","bio":"Teaches","subjectTags":["Java"," JAVA ","JavaScript"]}""");
        int offer = createOffer(tutor);

        mvc.perform(get("/api/profiles/search").param("tag", "jAvA"))
                .andExpect(jsonPath("$.content[*].id", contains(tutor)))
                .andExpect(jsonPath("$.content[0].subjectTags", contains("Java", "JavaScript")));
        mvc.perform(get("/api/listings/search").param("tag", "COLLections"))
                .andExpect(jsonPath("$.content[*].id", contains(offer)));
        for (String noMatch : new String[] {"jav", "%", "script"}) {
            mvc.perform(get("/api/profiles/search").param("tag", noMatch))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(0)));
            mvc.perform(get("/api/listings/search").param("tag", noMatch))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(0)));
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
                .andExpect(jsonPath("$.content", hasSize(0)));
        mvc.perform(get("/api/listings/by-owner/999999")).andExpect(status().isNotFound());
    }

    @Test
    void missingRecordsAndOwnersAreNotFound() throws Exception {
        int offer = createOffer(createProfile(ASHA));
        String unknownOwner = "{\"title\":\"Title\",\"description\":\"Description\",\"topicTags\":[],\"ownerId\":999999}";

        mvc.perform(get("/api/profiles/999999")).andExpect(status().isNotFound());
        send(put("/api/profiles/999999"), BEN).andExpect(status().isNotFound());
        send(patch("/api/profiles/999999"), "{}").andExpect(status().isNotFound());
        mvc.perform(get("/api/listings/999999")).andExpect(status().isNotFound());
        send(patch("/api/listings/999999"), "{}").andExpect(status().isNotFound());
        send(post("/api/listings"), unknownOwner).andExpect(status().isNotFound());
        send(put("/api/listings/{id}", offer), unknownOwner).andExpect(status().isNotFound());
        send(patch("/api/listings/{id}", offer), "{\"ownerId\":999999}").andExpect(status().isNotFound());
    }
}
