package gt.edu.cunoc.electoral.padron;

import static org.assertj.core.api.Assertions.assertThat;

import gt.edu.cunoc.electoral.FakeCivilRegistryConfiguration;
import gt.edu.cunoc.electoral.TestcontainersConfiguration;
import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.CitizenRecord;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionProgrammed;
import gt.edu.cunoc.electoral.shared.security.JwtTokenIssuer;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

// Empadronamiento de punta a punta por HTTP real: cupo bajo concurrencia, una vez por ciudadano,
// y la copia de mesas al programar (reacción normal, repetida y perdida)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class EnrollmentIntegrationTests {
    private static final String ELECTION = "GT-2027";

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private JwtTokenIssuer tokens;

    @Autowired
    private ApplicationEventPublisher events;

    @Autowired
    private TransactionTemplate transactions;

    private final HttpClient http = HttpClient.newHttpClient();

    @BeforeEach
    void emptyElectionsAndPadron() {
        jdbc.sql("TRUNCATE padron.enrollments, padron.table_seats, elections.elections CASCADE").update();
    }

    @Test
    void allocatesExactlyTheAvailableSeatsUnderConcurrentRequests() throws Exception {
        givenProgrammedElectionWithOneTable(10);
        var start = new CountDownLatch(1);

        List<Integer> statuses;
        try (var pool = Executors.newFixedThreadPool(25)) {
            List<Future<Integer>> results = IntStream.rangeClosed(1, 50)
                    .mapToObj(n -> pool.submit(() -> {
                        start.await();
                        return enroll(1000L + n, cui(n)).statusCode();
                    }))
                    .toList();
            start.countDown();
            statuses = results.stream().map(EnrollmentIntegrationTests::join).toList();
        }

        assertThat(statuses).filteredOn(status -> status == 201).hasSize(10);
        assertThat(statuses).filteredOn(status -> status == 422).hasSize(40);
        assertThat(jdbc.sql("SELECT occupied FROM padron.table_seats").query(Integer.class).single()).isEqualTo(10);
        assertThat(jdbc.sql("SELECT COUNT(*) FROM padron.enrollments").query(Long.class).single()).isEqualTo(10);
    }

    @Test
    void enrollsTheSameCitizenOnlyOnceUnderConcurrentRequests() throws Exception {
        givenProgrammedElectionWithOneTable(10);
        var start = new CountDownLatch(1);

        List<Integer> statuses;
        try (var pool = Executors.newFixedThreadPool(10)) {
            List<Future<Integer>> results = IntStream.range(0, 10)
                    .mapToObj(n -> pool.submit(() -> {
                        start.await();
                        return enroll(77L, cui(77)).statusCode();
                    }))
                    .toList();
            start.countDown();
            statuses = results.stream().map(EnrollmentIntegrationTests::join).toList();
        }

        assertThat(statuses).filteredOn(status -> status == 201).hasSize(1);
        assertThat(statuses).filteredOn(status -> status == 409).hasSize(9);
        assertThat(jdbc.sql("SELECT occupied FROM padron.table_seats").query(Integer.class).single()).isEqualTo(1);
    }

    @Test
    void showsWhereTheCitizenVotes() throws Exception {
        givenProgrammedElectionWithOneTable(10);
        assertThat(get("/enrollments/me", citizenToken(5L, cui(5))).statusCode()).isEqualTo(404);

        var enrolled = enroll(5L, cui(5));
        var mine = get("/enrollments/me", citizenToken(5L, cui(5)));

        assertThat(enrolled.statusCode()).isEqualTo(201);
        assertThat(enrolled.body()).contains("\"tableCode\":\"M-1\"", "\"centerAddress\":\"6a avenida, zona 1\"");
        assertThat(mine.statusCode()).isEqualTo(200);
        assertThat(mine.body()).contains("\"centerCode\":\"C-1\"", "\"enrolledAt\"");
    }

    @Test
    void savesTheConfirmedEnrollmentWithoutCui() throws Exception {
        givenProgrammedElectionWithOneTable(10);

        enroll(6L, cui(6));

        String envelope = jdbc.sql("""
                SELECT envelope FROM messaging.outbox_events
                 WHERE type = 'EmpadronamientoConfirmado' ORDER BY id DESC LIMIT 1
                """).query(String.class).single();
        assertThat(envelope).contains("\"citizenAccountId\":6", "\"tableCode\":\"M-1\"").doesNotContain(cui(6));
    }

    @Test
    void rejectsIneligibleCitizensWithoutTakingASeat() throws Exception {
        givenProgrammedElectionWithOneTable(10);
        FakeCivilRegistryConfiguration.given(new CitizenRecord(cui(201), "No", "Habilitado",
                LocalDate.of(1990, 1, 1), "01", "0101", false));
        FakeCivilRegistryConfiguration.given(new CitizenRecord(cui(202), "Menor", "De Edad",
                LocalDate.of(2012, 1, 1), "01", "0101", true));
        FakeCivilRegistryConfiguration.given(new CitizenRecord(cui(203), "Sin", "Mesa",
                LocalDate.of(1990, 1, 1), "09", "0901", true));

        assertThat(enroll(201L, cui(201)).statusCode()).isEqualTo(422);
        assertThat(enroll(202L, cui(202)).statusCode()).isEqualTo(422);
        assertThat(enroll(203L, cui(203)).statusCode()).isEqualTo(422);
        var unavailable = enroll(204L, FakeCivilRegistryConfiguration.UNAVAILABLE_CUI);
        assertThat(unavailable.statusCode()).isEqualTo(503);
        assertThat(unavailable.headers().firstValue("Content-Type").orElseThrow())
                .startsWith("application/problem+json");
        assertThat(jdbc.sql("SELECT COALESCE(SUM(occupied), 0) FROM padron.table_seats").query(Integer.class)
                .single()).isZero();
        assertThat(jdbc.sql("SELECT COUNT(*) FROM padron.enrollments").query(Long.class).single()).isZero();
    }

    @Test
    void rejectsEnrollmentOutsideTheProgrammedPhase() throws Exception {
        Long electionId = givenProgrammedElectionWithOneTable(10);
        jdbc.sql("UPDATE elections.elections SET status = 'ABIERTA' WHERE id = :id").param("id", electionId).update();

        assertThat(enroll(9L, cui(9)).statusCode()).isEqualTo(409);
    }

    @Test
    void rejectsEnrollmentByNonCitizens() throws Exception {
        givenProgrammedElectionWithOneTable(10);

        var response = post("/enrollments", tokens.issue("1", "ADMIN", null));

        assertThat(response.statusCode()).isEqualTo(403);
    }

    @Test
    void copiesTablesOnceWhenTheElectionIsProgrammedAndWhenTheEventRepeats() {
        Long electionId = givenProgrammedElectionWithOneTable(10);

        publishProgrammed(electionId);
        publishProgrammed(electionId);

        assertThat(jdbc.sql("SELECT COUNT(*) FROM padron.table_seats WHERE election_id = :id")
                .param("id", electionId).query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void copiesTablesOnFirstEnrollmentWhenTheReactionWasLost() throws Exception {
        Long electionId = givenProgrammedElectionWithOneTable(10);
        assertThat(jdbc.sql("SELECT COUNT(*) FROM padron.table_seats").query(Long.class).single()).isZero();

        assertThat(enroll(3L, cui(3)).statusCode()).isEqualTo(201);

        assertThat(jdbc.sql("SELECT capacity FROM padron.table_seats WHERE election_id = :id")
                .param("id", electionId).query(Integer.class).single()).isEqualTo(10);
    }

    @Test
    void reportsTotalsAndOccupancyToTheAdministrator() throws Exception {
        givenProgrammedElectionWithOneTable(10);
        enroll(11L, cui(11));
        enroll(12L, cui(12));
        String admin = tokens.issue("1", "ADMIN", null);

        var report = get("/enrollments?municipalityCode=0101&size=1", admin);
        var occupancy = get("/table-occupancy", admin);

        assertThat(report.statusCode()).isEqualTo(200);
        assertThat(report.body()).contains("\"totalEnrolled\":2", "\"totalCapacity\":10", "\"size\":1");
        assertThat(occupancy.body()).contains("\"occupied\":2", "\"available\":8");
        assertThat(get("/enrollments", citizenToken(11L, cui(11))).statusCode()).isEqualTo(403);
    }

    private Long givenProgrammedElectionWithOneTable(int capacity) {
        Long electionId = jdbc.sql("""
                INSERT INTO elections.elections (code, name, status, party_deadline, candidacy_deadline,
                    enrollment_deadline, starts_at, closes_at)
                VALUES (:code, 'Generales 2027', 'PROGRAMADA', now() - interval '3 days', now() - interval '2 days',
                    now() + interval '10 days', now() + interval '20 days', now() + interval '21 days')
                RETURNING id
                """).param("code", ELECTION).query(Long.class).single();
        Long centerId = jdbc.sql("""
                INSERT INTO elections.voting_centers (election_id, code, name, address, department_code,
                    municipality_code)
                VALUES (:electionId, 'C-1', 'Escuela Central', '6a avenida, zona 1', '01', '0101')
                RETURNING id
                """).param("electionId", electionId).query(Long.class).single();
        jdbc.sql("INSERT INTO elections.voting_tables (center_id, code, capacity) VALUES (:centerId, 'M-1', :capacity)")
                .param("centerId", centerId).param("capacity", capacity).update();
        return electionId;
    }

    private void publishProgrammed(Long electionId) {
        transactions.executeWithoutResult(status -> events.publishEvent(new ElectionProgrammed(electionId)));
    }

    private HttpResponse<String> enroll(long accountId, String cui) throws Exception {
        return post("/enrollments", citizenToken(accountId, cui));
    }

    private String citizenToken(long accountId, String cui) {
        return tokens.issue(String.valueOf(accountId), "CITIZEN", cui);
    }

    private HttpResponse<String> post(String path, String token) throws Exception {
        return http.send(request(path, token).POST(HttpRequest.BodyPublishers.noBody()).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> get(String path, String token) throws Exception {
        return http.send(request(path, token).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest.Builder request(String path, String token) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/elections/" + ELECTION + path))
                .header("Authorization", "Bearer " + token);
    }

    private static String cui(int n) {
        return String.format("%013d", 3_000_000_000_000L + n);
    }

    private static Integer join(Future<Integer> future) {
        try {
            return future.get();
        } catch (Exception failure) {
            throw new IllegalStateException(failure);
        }
    }
}
