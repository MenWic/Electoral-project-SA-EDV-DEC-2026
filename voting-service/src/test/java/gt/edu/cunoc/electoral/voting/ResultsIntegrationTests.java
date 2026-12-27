package gt.edu.cunoc.electoral.voting;

import static gt.edu.cunoc.electoral.voting.VotingFixtures.ELECTION;
import static gt.edu.cunoc.electoral.voting.VotingFixtures.account;
import static gt.edu.cunoc.electoral.voting.VotingFixtures.blankBallot;
import static gt.edu.cunoc.electoral.voting.VotingFixtures.cui;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import gt.edu.cunoc.electoral.TestTokens;
import gt.edu.cunoc.electoral.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.rabbitmq.RabbitMQContainer;

// Participación y resultados de punta a punta: 3 empadronados en 0101, 2 votos (uno en blanco), cierre con
// escrutinio automático y publicación preliminar y definitiva (JSON y PDF)
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, VotingFixtures.class})
class ResultsIntegrationTests {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private VotingFixtures fixtures;

    @Autowired
    private RabbitMQContainer broker;

    @BeforeEach
    void openElectionWithTwoVotes() throws Exception {
        fixtures.openElection(3);
        vote(1, fixtures.ballotForAnaAndLuis());
        vote(2, blankBallot());
    }

    @Test
    void showsParticipationToAnyoneWhileOpenWithoutPreferences() throws Exception {
        var participation = send(get(url("/participation")));

        assertThat(participation.getStatus()).isEqualTo(200);
        assertThat(participation.getContentAsString()).contains("\"electionStatus\":\"ABIERTA\"", "\"enrolled\":3",
                "\"ballots\":2", "\"participation\":66.67", "\"abstention\":33.33").doesNotContain("Ana L");
        assertThat(send(get(url("/results"))).getStatus()).isEqualTo(409);
        assertThat(publish("PRELIMINAR")).as("sin cerrar no hay resultados").isEqualTo(409);
    }

    @Test
    void publishesTheSameCountAsPreliminaryAndFinal() throws Exception {
        fixtures.closeElection();
        assertThat(jdbc.sql("SELECT COUNT(*) FROM voting.tally_rows").query(Long.class).single())
                .as("Ana, Marta y blanco en presidencia; Luis y blanco en alcaldía").isEqualTo(5);
        assertThat(send(get(url("/results"))).getStatus()).isEqualTo(409);
        assertThat(publish("DEFINITIVO")).as("antes de los preliminares").isEqualTo(409);

        assertThat(publish("PRELIMINAR")).isEqualTo(200);
        assertThat(results()).contains("\"publicationStatus\":\"PRELIMINAR\"", "\"totalBallots\":2",
                "\"candidateNames\":\"Ana López\",\"partyName\":\"Partido PAZ\",\"partyAcronym\":\"PAZ\",\"votes\":1,"
                        + "\"percentage\":50.00",
                "\"candidateNames\":\"Marta Ruiz\",\"partyName\":\"Partido PVE\",\"partyAcronym\":\"PVE\",\"votes\":0");
        assertThat(pdf().getStatus()).isEqualTo(409);
        assertThat(publish("PRELIMINAR")).as("solo una vez").isEqualTo(409);

        assertThat(publish("DEFINITIVO")).isEqualTo(200);
        assertThat(results()).contains("\"publicationStatus\":\"DEFINITIVO\"", "\"totalBallots\":2");
        assertThat(send(get(url("/participation"))).getContentAsString())
                .contains("\"electionStatus\":\"PUBLICADA\"");
        var pdf = pdf();
        assertThat(pdf.getContentType()).startsWith("application/pdf");
        assertThat(new String(pdf.getContentAsByteArray(), 0, 4)).isEqualTo("%PDF");
    }

    @Test
    void publishesFinalResultsWithRabbitDownAndNotifiesWhenItReturns() throws Exception {
        fixtures.closeElection();
        publish("PRELIMINAR");
        await().until(() -> pendingEvents() == 0);

        broker.execInContainer("rabbitmqctl", "stop_app");
        try {
            assertThat(publish("DEFINITIVO")).isEqualTo(200);
            assertThat(pendingEvents()).isEqualTo(1);
        } finally {
            broker.execInContainer("rabbitmqctl", "start_app");
        }

        await().until(() -> pendingEvents() == 0);
    }

    @Test
    void onlyTheAdministratorPublishes() throws Exception {
        assertThat(publish("PRELIMINAR", TestTokens.citizen(account(1), cui(1)))).isEqualTo(403);
        assertThat(publish("PRELIMINAR", TestTokens.reviewer(2))).isEqualTo(403);
        assertThat(publish("PRELIMINAR", request -> request)).isEqualTo(401);
        assertThat(publish("SIN_PUBLICAR")).isEqualTo(400);
    }

    private long pendingEvents() {
        return jdbc.sql("SELECT COUNT(*) FROM messaging.outbox_events WHERE published_at IS NULL")
                .query(Long.class).single();
    }

    private String results() throws Exception {
        // Un navegador también recibe JSON por defecto
        var response = send(get(url("/results")).header("Accept", "text/html,*/*;q=0.8"));
        assertThat(response.getStatus()).isEqualTo(200);
        return response.getContentAsString();
    }

    private MockHttpServletResponse pdf() throws Exception {
        return send(get(url("/results")).accept(MediaType.APPLICATION_PDF));
    }

    private int publish(String status) throws Exception {
        return publish(status, TestTokens.admin(1));
    }

    private int publish(String status, RequestPostProcessor token) throws Exception {
        return send(post(url("/results/publications")).with(token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\": \"" + status + "\"}")).getStatus();
    }

    private void vote(int voter, String ballot) throws Exception {
        assertThat(send(post(url("/votes")).with(TestTokens.citizen(account(voter), cui(voter)))
                .contentType(MediaType.APPLICATION_JSON).content(ballot)).getStatus()).isEqualTo(201);
    }

    private MockHttpServletResponse send(MockHttpServletRequestBuilder request) throws Exception {
        var response = mvc.perform(request).andReturn().getResponse();
        response.setDefaultCharacterEncoding("UTF-8");
        return response;
    }

    private static String url(String path) {
        return "/api/v1/elections/" + ELECTION + path;
    }
}
