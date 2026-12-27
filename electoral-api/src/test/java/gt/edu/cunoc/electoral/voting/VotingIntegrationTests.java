package gt.edu.cunoc.electoral.voting;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import gt.edu.cunoc.electoral.ElectionFixtures;
import gt.edu.cunoc.electoral.TestcontainersConfiguration;
import gt.edu.cunoc.electoral.shared.security.JwtTokenIssuer;
import gt.edu.cunoc.electoral.voting.core.moduleapi.IBallotTally;
import gt.edu.cunoc.electoral.voting.core.moduleapi.TallyCount;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

// Votación de punta a punta por HTTP real: programar, empadronarse, abrir, votar y cerrar
// Protege la papeleta única bajo concurrencia y el secreto del voto (esquema, logs y xmin tras el cierre)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class VotingIntegrationTests {
    private static final String ELECTION = "GT-2027";

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private JwtTokenIssuer tokens;

    @Autowired
    private IBallotTally tally;

    private final HttpClient http = HttpClient.newHttpClient();
    private Long presidentOption;
    private Long mayorOption;

    @BeforeEach
    void openElectionWithEnrolledCitizens() throws Exception {
        jdbc.sql("""
                TRUNCATE voting.ballot_selections, voting.cast_ballots, voting.participations, voting.ballot_options,
                    voting.shuffled_elections, padron.enrollments, padron.table_seats, elections.elections CASCADE
                """).update();
        var fixtures = new ElectionFixtures(jdbc);
        Long electionId = fixtures.electionReadyToSchedule(ELECTION);
        fixtures.centerWithTable(electionId, "0101", 20);
        Long azul = fixtures.approvedParty(electionId, "PAZ", 900L);
        Long verde = fixtures.approvedParty(electionId, "PVE", 901L);
        fixtures.approvedCandidacy(electionId, azul, "PRESIDENCIA", null, "Ana López");
        fixtures.approvedCandidacy(electionId, verde, "PRESIDENCIA", null, "Marta Ruiz");
        fixtures.approvedCandidacy(electionId, azul, "ALCALDIA", "0101", "Luis Pérez");

        assertThat(post("/transitions", admin(), "{\"action\": \"SCHEDULE\"}").statusCode()).isEqualTo(200);
        for (int n = 1; n <= 3; n++) {
            assertThat(post("/enrollments", citizen(n), "").statusCode()).isEqualTo(201);
        }
        jdbc.sql("""
                UPDATE elections.elections SET enrollment_deadline = now() - interval '2 minutes',
                    starts_at = now() - interval '1 minute' WHERE id = :id
                """).param("id", electionId).update();
        assertThat(post("/transitions", admin(), "{\"action\": \"OPEN\"}").statusCode()).isEqualTo(200);

        presidentOption = optionId("Ana López");
        mayorOption = optionId("Luis Pérez");
    }

    @Test
    void showsPresidentialCandidatesAndTheMayorsOfTheVotersMunicipality() throws Exception {
        var ballot = get("/ballot", citizen(1));

        assertThat(ballot.statusCode()).isEqualTo(200);
        assertThat(ballot.body()).contains("\"municipalityCode\":\"0101\"", "Ana López", "Marta Ruiz", "Luis Pérez");
        assertThat(get("/ballot", citizen(99)).statusCode()).isEqualTo(422);
    }

    @Test
    void acceptsOneBallotWhenTheSameCitizenVotesTenTimesAtOnce() throws Exception {
        var start = new CountDownLatch(1);

        List<Integer> statuses;
        try (var pool = Executors.newFixedThreadPool(10)) {
            List<Future<Integer>> results = IntStream.range(0, 10)
                    .mapToObj(n -> pool.submit(() -> {
                        start.await();
                        return vote(citizen(1), validBallot()).statusCode();
                    }))
                    .toList();
            start.countDown();
            statuses = results.stream().map(VotingIntegrationTests::join).toList();
        }

        assertThat(statuses).filteredOn(status -> status == 201).hasSize(1);
        assertThat(statuses).filteredOn(status -> status == 409).hasSize(9);
        assertThat(count("voting.participations")).isEqualTo(1);
        assertThat(count("voting.cast_ballots")).isEqualTo(1);
        assertThat(count("voting.ballot_selections")).isEqualTo(2);
    }

    @Test
    void rejectsIncompleteBallotsAndNonEnrolledCitizensWithoutStoringAnything() throws Exception {
        var incomplete = vote(citizen(1), """
                {"selections": [{"position": "PRESIDENCIA", "optionId": %d}]}
                """.formatted(presidentOption));
        var mayorAsPresident = vote(citizen(1), """
                {"selections": [{"position": "PRESIDENCIA", "optionId": %d}, {"position": "ALCALDIA", "blank": true}]}
                """.formatted(mayorOption));

        assertThat(incomplete.statusCode()).isEqualTo(422);
        assertThat(mayorAsPresident.statusCode()).isEqualTo(422);
        assertThat(vote(citizen(99), validBallot()).statusCode()).isEqualTo(422);
        assertThat(count("voting.participations")).isZero();
        assertThat(count("voting.cast_ballots")).isZero();
    }

    @Test
    void neitherTheResponseNorTheLogsRevealWhoVotedOrTheBallot(CapturedOutput output) throws Exception {
        long eventsBefore = count("messaging.outbox_events");

        var response = vote(citizen(2), validBallot());

        String ballotId = jdbc.sql("SELECT id::text FROM voting.cast_ballots").query(String.class).single();
        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(response.body()).isEmpty();
        assertThat(response.headers().firstValue("Location")).isEmpty();
        assertThat(output.getAll()).doesNotContain(cui(2), ballotId, "/votes", "Papeleta aceptada");
        assertThat(count("messaging.outbox_events")).isEqualTo(eventsBefore);
    }

    @Test
    void ballotTablesHaveNoColumnThatPointsToTheCitizenTheTableOrTheTime() {
        List<String> columns = jdbc.sql("""
                SELECT table_name || '.' || column_name FROM information_schema.columns
                WHERE table_schema = 'voting' AND table_name IN ('cast_ballots', 'ballot_selections')
                """).query(String.class).list();

        assertThat(columns).containsExactlyInAnyOrder("cast_ballots.id", "cast_ballots.election_id",
                "cast_ballots.municipality_code", "ballot_selections.ballot_id", "ballot_selections.position",
                "ballot_selections.option_id");
    }

    @Test
    void afterClosingBallotsAreShuffledOnceAndCountedWithBlanks() throws Exception {
        vote(citizen(1), validBallot());
        vote(citizen(2), """
                {"selections": [{"position": "PRESIDENCIA", "blank": true}, {"position": "ALCALDIA", "blank": true}]}
                """);
        assertThat(sharedTransactionIds()).isEqualTo(2);
        jdbc.sql("UPDATE elections.elections SET closes_at = now() - interval '1 second' WHERE code = :code")
                .param("code", ELECTION).update();

        assertThat(post("/transitions", admin(), "{\"action\": \"CLOSE\"}").statusCode()).isEqualTo(200);

        Long electionId = jdbc.sql("SELECT id FROM elections.elections").query(Long.class).single();
        assertThat(sharedTransactionIds()).isZero();
        assertThat(count("voting.shuffled_elections")).isEqualTo(1);
        List<TallyCount> counts = tally.countsOf(electionId);
        assertThat(counts).extracting(TallyCount::position, TallyCount::blank, TallyCount::candidateNames,
                        TallyCount::votes)
                .containsExactlyInAnyOrder(
                        tuple("PRESIDENCIA", false, "Ana López", 1L),
                        tuple("PRESIDENCIA", true, null, 1L),
                        tuple("ALCALDIA", false, "Luis Pérez", 1L),
                        tuple("ALCALDIA", true, null, 1L));
        assertThat(vote(citizen(3), validBallot()).statusCode()).isEqualTo(409);
    }

    // Papeletas que comparten id de transacción con alguna participación
    private long sharedTransactionIds() {
        return jdbc.sql("""
                SELECT COUNT(*) FROM voting.cast_ballots b
                WHERE EXISTS (SELECT 1 FROM voting.participations p WHERE p.xmin = b.xmin)
                """).query(Long.class).single();
    }

    private String validBallot() {
        return """
                {"selections": [{"position": "PRESIDENCIA", "optionId": %d}, {"position": "ALCALDIA", "optionId": %d}]}
                """.formatted(presidentOption, mayorOption);
    }

    private Long optionId(String candidateNames) {
        return jdbc.sql("SELECT id FROM voting.ballot_options WHERE candidate_names = :names")
                .param("names", candidateNames).query(Long.class).single();
    }

    private long count(String table) {
        return jdbc.sql("SELECT COUNT(*) FROM " + table).query(Long.class).single();
    }

    private HttpResponse<String> vote(String token, String body) throws Exception {
        return post("/votes", token, body);
    }

    private String admin() {
        return tokens.issue("1", "ADMIN", null);
    }

    private String citizen(int n) {
        return tokens.issue(String.valueOf(5000 + n), "CITIZEN", cui(n));
    }

    private static String cui(int n) {
        return String.format("%013d", 4_000_000_000_000L + n);
    }

    private HttpResponse<String> post(String path, String token, String body) throws Exception {
        return http.send(request(path, token).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> get(String path, String token) throws Exception {
        return http.send(request(path, token).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest.Builder request(String path, String token) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/elections/" + ELECTION + path))
                .header("Authorization", "Bearer " + token);
    }

    private static Integer join(Future<Integer> future) {
        try {
            return future.get();
        } catch (Exception failure) {
            throw new IllegalStateException(failure);
        }
    }
}
