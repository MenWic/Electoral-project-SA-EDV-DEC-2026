package gt.edu.cunoc.electoral.results;

import static org.assertj.core.api.Assertions.assertThat;

import gt.edu.cunoc.electoral.ElectionFixtures;
import gt.edu.cunoc.electoral.TestcontainersConfiguration;
import gt.edu.cunoc.electoral.shared.security.JwtTokenIssuer;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

// Participación y resultados de punta a punta: 3 empadronados en 0101, 2 votos (uno en blanco),
// cierre con escrutinio automático y publicación preliminar y definitiva (JSON y PDF)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class ResultsIntegrationTests {
    private static final String ELECTION = "GT-2027";

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private JwtTokenIssuer tokens;

    private final HttpClient http = HttpClient.newHttpClient();
    private Long electionId;

    @BeforeEach
    void openElectionWithTwoVotes() throws Exception {
        jdbc.sql("""
                TRUNCATE results.tally_rows, voting.ballot_selections, voting.cast_ballots, voting.participations,
                    voting.ballot_options, voting.shuffled_elections, padron.enrollments, padron.table_seats,
                    elections.elections CASCADE
                """).update();
        var fixtures = new ElectionFixtures(jdbc);
        electionId = fixtures.electionReadyToSchedule(ELECTION);
        fixtures.centerWithTable(electionId, "0101", 20);
        Long azul = fixtures.approvedParty(electionId, "PAZ", 900L);
        Long verde = fixtures.approvedParty(electionId, "PVE", 901L);
        fixtures.approvedCandidacy(electionId, azul, "PRESIDENCIA", null, "Ana López");
        fixtures.approvedCandidacy(electionId, verde, "PRESIDENCIA", null, "Marta Ruiz");
        fixtures.approvedCandidacy(electionId, azul, "ALCALDIA", "0101", "Luis Pérez");
        assertThat(transition("SCHEDULE")).isEqualTo(200);
        for (int n = 1; n <= 3; n++) {
            assertThat(send("POST", "/enrollments", citizen(n), "").statusCode()).isEqualTo(201);
        }
        moveDates("enrollment_deadline = now() - interval '2 minutes', starts_at = now() - interval '1 minute'");
        assertThat(transition("OPEN")).isEqualTo(200);
        vote(1, """
                {"selections": [{"position": "PRESIDENCIA", "optionId": %d}, {"position": "ALCALDIA", "optionId": %d}]}
                """.formatted(optionId("Ana López"), optionId("Luis Pérez")));
        vote(2, """
                {"selections": [{"position": "PRESIDENCIA", "blank": true}, {"position": "ALCALDIA", "blank": true}]}
                """);
    }

    @Test
    void showsParticipationToAnyoneWhileOpenWithoutPreferences() throws Exception {
        var participation = send("GET", "/participation", null, null);

        assertThat(participation.statusCode()).isEqualTo(200);
        assertThat(participation.body()).contains("\"enrolled\":3", "\"ballots\":2", "\"participation\":66.67",
                "\"abstention\":33.33").doesNotContain("Ana López");
        assertThat(send("GET", "/results", null, null).statusCode()).isEqualTo(409);
    }

    @Test
    void consolidatesOnCloseAndPublishesTheSameCountAsPreliminaryAndFinal() throws Exception {
        moveDates("closes_at = now() - interval '1 second'");
        assertThat(transition("CLOSE")).isEqualTo(200);
        assertThat(jdbc.sql("SELECT COUNT(*) FROM results.tally_rows").query(Long.class).single())
                .as("Ana, Marta y blanco en presidencia; Luis y blanco en alcaldía").isEqualTo(5);
        assertThat(send("GET", "/results", null, null).statusCode()).isEqualTo(409);

        assertThat(transition("PUBLISH_PRELIMINARY_RESULTS")).isEqualTo(200);
        var preliminary = send("GET", "/results", null, null);
        assertThat(preliminary.statusCode()).isEqualTo(200);
        assertThat(preliminary.body()).contains("\"publicationStatus\":\"PRELIMINAR\"", "\"totalBallots\":2",
                "\"candidateNames\":\"Ana López\",\"partyName\":\"Partido PAZ\",\"partyAcronym\":\"PAZ\",\"votes\":1,"
                        + "\"percentage\":50.00",
                "\"candidateNames\":\"Marta Ruiz\",\"partyName\":\"Partido PVE\",\"partyAcronym\":\"PVE\",\"votes\":0");
        assertThat(pdf().statusCode()).isEqualTo(409);

        assertThat(transition("PUBLISH_FINAL_RESULTS")).isEqualTo(200);
        var browserLike = http.send(request("/results", null).header("Accept", "text/html,*/*;q=0.8").GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(browserLike.body()).as("JSON por defecto").contains("\"publicationStatus\":\"DEFINITIVO\"");
        var pdf = pdf();
        assertThat(pdf.statusCode()).isEqualTo(200);
        assertThat(pdf.headers().firstValue("Content-Type").orElseThrow()).startsWith("application/pdf");
        assertThat(new String(pdf.body(), 0, 4)).isEqualTo("%PDF");
    }

    private HttpResponse<byte[]> pdf() throws Exception {
        return http.send(request("/results", null).header("Accept", "application/pdf").GET().build(),
                HttpResponse.BodyHandlers.ofByteArray());
    }

    private void vote(int citizen, String body) throws Exception {
        assertThat(send("POST", "/votes", citizen(citizen), body).statusCode()).isEqualTo(201);
    }

    private int transition(String action) throws Exception {
        return send("POST", "/transitions", tokens.issue("1", "ADMIN", null),
                "{\"action\": \"" + action + "\"}").statusCode();
    }

    private void moveDates(String assignments) {
        jdbc.sql("UPDATE elections.elections SET " + assignments + " WHERE id = :id").param("id", electionId).update();
    }

    private Long optionId(String candidateNames) {
        return jdbc.sql("SELECT id FROM voting.ballot_options WHERE candidate_names = :names")
                .param("names", candidateNames).query(Long.class).single();
    }

    private String citizen(int n) {
        return tokens.issue(String.valueOf(6000 + n), "CITIZEN", String.format("%013d", 5_000_000_000_000L + n));
    }

    private HttpResponse<String> send(String method, String path, String token, String body) throws Exception {
        var request = request(path, token).header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body));
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest.Builder request(String path, String token) {
        var builder = HttpRequest.newBuilder(
                URI.create("http://localhost:" + port + "/api/v1/elections/" + ELECTION + path));
        return token == null ? builder : builder.header("Authorization", "Bearer " + token);
    }
}
