package gt.edu.cunoc.electoral.padron;

import static gt.edu.cunoc.electoral.padron.EnrollmentFixtures.ELECTION;
import static gt.edu.cunoc.electoral.padron.EnrollmentFixtures.cui;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import gt.edu.cunoc.electoral.ElectoralApiStub;
import gt.edu.cunoc.electoral.ElectoralApiStub.Failure;
import gt.edu.cunoc.electoral.TestTokens;
import gt.edu.cunoc.electoral.TestcontainersConfiguration;
import gt.edu.cunoc.electoral.padron.core.SagaRecovery;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

// Perfil demo: el padrón falla después de reservar para un CUI elegido y la SAGA deshace la reserva
@SpringBootTest(properties = "electoral.demo.failing-cui=3000000000099")
@ActiveProfiles("demo")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class DemoCompensationIntegrationTests {
    private static final String URL = "/api/v1/elections/" + ELECTION;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private SagaRecovery recovery;

    @Autowired
    private CircuitBreakerRegistry circuits;

    @Test
    void releasesTheSeatInTheSameRequest() throws Exception {
        EnrollmentFixtures.givenProgrammedElection(jdbc, circuits, 1);

        mvc.perform(post(URL + "/enrollments").with(TestTokens.citizen(99, cui(99))))
                .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.requestId").isNotEmpty());

        mvc.perform(get(URL + "/enrollment-requests/me").with(TestTokens.citizen(99, cui(99))))
                .andExpect(jsonPath("$.status").value("COMPENSADA"))
                .andExpect(jsonPath("$.steps[-1].name").value("LUGAR_LIBERADO"));
        assertThat(ElectoralApiStub.occupied()).isZero();
        assertThat(jdbc.sql("SELECT COUNT(*) FROM padron.enrollments").query(Long.class).single()).isZero();
        mvc.perform(post(URL + "/enrollments").with(TestTokens.citizen(100, cui(100))))
                .andExpect(status().isCreated());
    }

    @Test
    void leavesTheReleaseToRecoveryIfElectoralApiIsDown() throws Exception {
        EnrollmentFixtures.givenProgrammedElection(jdbc, circuits, 1);
        ElectoralApiStub.failOnRelease(Failure.UNAVAILABLE);

        mvc.perform(post(URL + "/enrollments").with(TestTokens.citizen(99, cui(99))))
                .andExpect(status().isGatewayTimeout()).andExpect(jsonPath("$.requestId").isNotEmpty());
        assertThat(ElectoralApiStub.occupied()).isEqualTo(1);

        ElectoralApiStub.failOnRelease(Failure.NONE);
        recovery.compensateUnfinished();
        assertThat(ElectoralApiStub.occupied()).isZero();
    }
}
