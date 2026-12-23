package edu.sst.peertutoringexchange;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

/** The five paginated routes. */
class PaginationApiTests extends ApiTestSupport {

    private static final List<String> ROUTES = List.of("/api/profiles?", "/api/profiles/search?tag=JAVA&",
            "/api/listings?", "/api/listings/search?tag=JAVA&", "/api/listings/by-owner/%d?");

    @Test
    void everyRoutePagesInIdOrderWithCorrectTotals() throws Exception {
        List<Integer> tutors = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            tutors.add(createProfile(ASHA.replace("asha@", "asha" + i + "@")));
        }
        List<Integer> offerIds = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            offerIds.add(idOf(send(post("/api/listings"), """
                    {"title":"Offer","description":"For beginners","topicTags":["Java","lists"],"ownerId":%d}"""
                    .formatted(tutors.get(0)))));
        }
        for (String route : ROUTES) {
            String url = route.formatted(tutors.get(0));
            List<Integer> ids = route.contains("profiles") ? tutors : offerIds;

            expectPage(mvc.perform(get(url)), 0, 10, 12, 2, true, false)
                    .andExpect(jsonPath("$.content[*].id", contains(ids.subList(0, 10).toArray())));
            expectPage(mvc.perform(get(url + "page=1&size=5")), 1, 5, 12, 3, false, false)
                    .andExpect(jsonPath("$.content[*].id", contains(ids.subList(5, 10).toArray())));
            expectPage(mvc.perform(get(url + "page=2&size=5")), 2, 5, 12, 3, false, true)
                    .andExpect(jsonPath("$.content[*].id", contains(ids.subList(10, 12).toArray())));
            expectPage(mvc.perform(get(url + "size=100")), 0, 100, 12, 1, true, true);
            expectPage(mvc.perform(get(url + "page=9&size=5")), 9, 5, 12, 3, false, true)
                    .andExpect(jsonPath("$.content", hasSize(0)));
            expectPage(mvc.perform(get(url + "page=2147483647&size=100")), Integer.MAX_VALUE, 100, 12, 1, false, true)
                    .andExpect(jsonPath("$.content", hasSize(0)));
        }
    }

    @Test
    void noMatchesIsBothFirstAndLastOnAnyPage() throws Exception {
        int tutor = createProfile(ASHA.replace("[\"java\"]", "[]"));
        for (String route : ROUTES.subList(1, 5)) {
            for (int page : new int[] {0, 3}) {
                expectPage(mvc.perform(get(route.formatted(tutor) + "page=" + page)), page, 10, 0, 0, true, true)
                        .andExpect(jsonPath("$.content", hasSize(0)));
            }
        }
    }

    private static ResultActions expectPage(ResultActions result, int page, int size, int totalElements,
            int totalPages, boolean first, boolean last) throws Exception {
        return result.andExpect(status().isOk())
                .andExpect(jsonPath("$.keys()", containsInAnyOrder(
                        "content", "page", "size", "totalElements", "totalPages", "first", "last")))
                .andExpect(jsonPath("$.page").value(page))
                .andExpect(jsonPath("$.size").value(size))
                .andExpect(jsonPath("$.totalElements").value(totalElements))
                .andExpect(jsonPath("$.totalPages").value(totalPages))
                .andExpect(jsonPath("$.first").value(first))
                .andExpect(jsonPath("$.last").value(last));
    }
}
