package edu.sst.peertutoringexchange;

import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import edu.sst.peertutoringexchange.controller.TutorProfileController;
import edu.sst.peertutoringexchange.service.TutorProfileService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Simulates a bug in the service to check that catchAll hides the details from the client. */
@WebMvcTest(TutorProfileController.class)
class UnexpectedErrorTests {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private TutorProfileService service;

    @Test
    void unexpectedExceptionGivesASafe500() throws Exception {
        given(service.findById(1L)).willThrow(new IllegalStateException("secret detail"));

        mvc.perform(get("/api/profiles/1")).andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Internal server error"))
                .andExpect(jsonPath("$.path").value("/api/profiles/1"))
                .andExpect(jsonPath("$.errors", aMapWithSize(0)))
                .andExpect(content().string(not(containsString("secret"))));
    }
}
