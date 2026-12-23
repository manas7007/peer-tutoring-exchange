package edu.sst.peertutoringexchange;

import static org.assertj.core.api.Assertions.assertThat;

import edu.sst.peertutoringexchange.dto.TutorProfileCreateRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileResponse;
import edu.sst.peertutoringexchange.dto.TutoringOfferCreateRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferResponse;
import edu.sst.peertutoringexchange.service.TutorProfileService;
import edu.sst.peertutoringexchange.service.TutoringOfferService;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

/** Starts the application, stops it, and starts it again on the same database file. */
class PersistenceAcrossRestartTests {

    @TempDir
    Path directory;

    @Test
    void recordsSurviveARestart() {
        TutorProfileResponse tutor;
        TutoringOfferResponse offer;
        try (ConfigurableApplicationContext firstRun = start()) {
            tutor = firstRun.getBean(TutorProfileService.class).create(new TutorProfileCreateRequest(
                    "Asha Rao", "asha@example.test", "Teaches Java to beginners", List.of("java")));
            offer = firstRun.getBean(TutoringOfferService.class).create(new TutoringOfferCreateRequest(
                    "Java collections practice", "Beginner exercises on lists and maps",
                    List.of("collections"), tutor.id()));
        }

        try (ConfigurableApplicationContext secondRun = start()) {
            assertThat(secondRun.getBean(TutorProfileService.class).findById(tutor.id())).isEqualTo(tutor);
            assertThat(secondRun.getBean(TutoringOfferService.class).findByOwnerId(tutor.id(), 0, 10).content())
                    .containsExactly(offer);
        }
    }

    private ConfigurableApplicationContext start() {
        return new SpringApplicationBuilder(PeerTutoringExchangeApplication.class)
                .web(WebApplicationType.NONE)
                .run("--spring.datasource.url=jdbc:h2:file:" + directory.resolve("tutoring") + ";MODE=PostgreSQL",
                        "--spring.jpa.hibernate.ddl-auto=update");
    }
}
