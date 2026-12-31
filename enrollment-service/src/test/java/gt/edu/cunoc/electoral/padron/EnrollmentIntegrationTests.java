package gt.edu.cunoc.electoral.padron;

import static gt.edu.cunoc.electoral.padron.EnrollmentFixtures.ELECTION;
import static gt.edu.cunoc.electoral.padron.EnrollmentFixtures.cui;
import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import gt.edu.cunoc.electoral.ElectoralApiStub;
import gt.edu.cunoc.electoral.ElectoralApiStub.Failure;
import gt.edu.cunoc.electoral.FakeCivilRegistryConfiguration;
import gt.edu.cunoc.electoral.TestTokens;
import gt.edu.cunoc.electoral.TestcontainersConfiguration;
import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.CitizenRecord;
import gt.edu.cunoc.electoral.padron.core.SagaRecovery;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.IntToLongFunction;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

// La SAGA de punta a punta, con PostgreSQL real y electoral-api fallando de cada forma que importa
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class EnrollmentIntegrationTests {
    private static final String URL = "/api/v1/elections/" + ELECTION;
    private static final List<String> STEPS = List.of("SOLICITUD_ACEPTADA", "CIUDADANO_VERIFICADO",
            "RESERVA_INTENTADA", "LUGAR_RESERVADO", "PADRON_REGISTRADO");
    private static final RequestPostProcessor ADMIN = TestTokens.admin(1);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private SagaRecovery recovery;

    @Autowired
    private CircuitBreakerRegistry circuits;

    @BeforeEach
    void programmedElection() {
        EnrollmentFixtures.givenProgrammedElection(jdbc, circuits, 10);
        jdbc.sql("DELETE FROM messaging.outbox_events").update();
    }

    @Test
    void enrollsAndShowsWhereTheCitizenVotes() throws Exception {
        assertThat(get("/enrollments/me", citizen(5)).getStatus()).isEqualTo(404);

        var enrolled = enroll(5);
        var mine = get("/enrollments/me", citizen(5));
        var request = get("/enrollment-requests/me", citizen(5));

        assertThat(enrolled.getStatus()).isEqualTo(201);
        assertThat(body(enrolled)).contains("\"tableCode\":\"M-1\"", "\"centerAddress\":\"6a avenida, zona 1\"");
        assertThat(body(mine)).contains("\"centerCode\":\"C-1\"", "\"enrolledAt\"");
        assertThat(JsonPath.<String>read(body(request), "$.status")).isEqualTo("COMPLETADA");
        assertThat(JsonPath.<List<String>>read(body(request), "$.steps[*].name")).isEqualTo(STEPS);
    }

    @Test
    void findsTheElectionByItsCodeInLowerCase() throws Exception {
        var response = mvc.perform(MockMvcRequestBuilders.get(URL.toLowerCase(Locale.ROOT) + "/enrollments")
                .with(ADMIN)).andReturn().getResponse();

        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void savesTheConfirmedEnrollmentWithoutCui() throws Exception {
        enroll(6);

        assertThat(jdbc.sql("SELECT envelope FROM messaging.outbox_events").query(String.class).single())
                .contains("EmpadronamientoConfirmado", "\"citizenAccountId\":6", "\"tableId\":4")
                .doesNotContain(cui(6));
    }

    @Test
    void enrollsTheSameCitizenOnlyOnceUnderConcurrentRequests() throws Exception {
        List<Integer> statuses = enrollAtOnce(10, n -> 77);

        assertThat(statuses).filteredOn(status -> status == 201).hasSize(1);
        assertThat(statuses).filteredOn(status -> status == 409).hasSize(9);
        assertThat(ElectoralApiStub.occupied()).isEqualTo(1);
    }

    @Test
    void enrollsExactlyTheAvailableSeatsUnderConcurrentRequests() throws Exception {
        List<Integer> statuses = enrollAtOnce(30, n -> 1_000L + n);

        assertThat(statuses).filteredOn(status -> status == 201).hasSize(10);
        assertThat(statuses).filteredOn(status -> status == 422).hasSize(20);
        assertThat(countEnrollments()).isEqualTo(10);
    }

    @Test
    void rejectsIneligibleCitizensWithoutRequestingASeat() throws Exception {
        FakeCivilRegistryConfiguration.given(new CitizenRecord(cui(201), "No", "Habilitado",
                LocalDate.of(1990, 1, 1), "01", "0101", false));
        FakeCivilRegistryConfiguration.given(new CitizenRecord(cui(202), "Menor", "De Edad",
                LocalDate.of(2012, 1, 1), "01", "0101", true));

        assertThat(enroll(201).getStatus()).isEqualTo(422);
        assertThat(enroll(202).getStatus()).isEqualTo(422);
        var unavailable = post("/enrollments",
                TestTokens.citizen(204, FakeCivilRegistryConfiguration.UNAVAILABLE_CUI));

        assertThat(unavailable.getStatus()).isEqualTo(503);
        assertThat(statusOf(requestIdOf(unavailable), 204)).isEqualTo("FALLIDA");
        assertThat(ElectoralApiStub.calls("PUT")).isEmpty();
        assertThat(enroll(204).getStatus()).as("tras FALLIDA puede reintentar").isEqualTo(201);
    }

    @Test
    void rejectsEnrollmentPastTheDeadlineOrOutsideThePhase() throws Exception {
        ElectoralApiStub.failOnReserve(Failure.CLOSED_PHASE);
        assertThat(enroll(9).getStatus()).isEqualTo(409);

        jdbc.sql("UPDATE padron.election_copies SET enrollment_deadline = now() - interval '1 second'").update();
        ElectoralApiStub.reset(10);
        assertThat(enroll(9).getStatus()).isEqualTo(409);
        assertThat(ElectoralApiStub.calls("PUT")).isEmpty();
    }

    @Test
    void compensatesWhenTheReservationAnswersTooLate() throws Exception {
        ElectoralApiStub.failOnReserve(Failure.SLOW_AFTER_RESERVING);

        assertPendingThenCompensated(21);
    }

    @Test
    void compensatesWhenTheConnectionIsCutAfterReserving() throws Exception {
        ElectoralApiStub.failOnReserve(Failure.CUT_AFTER_RESERVING);

        assertPendingThenCompensated(22);
    }

    @Test
    void compensatesWhatAnInterruptedExecutionLeft() throws Exception {
        UUID requested = givenInterruptedSaga(31, "RESERVA_INTENTADA");
        UUID reserved = givenInterruptedSaga(32, "LUGAR_RESERVADO");
        UUID beforeSeat = givenInterruptedSaga(33, "CIUDADANO_VERIFICADO");
        ElectoralApiStub.givenReservedSeat(reserved.toString());

        recovery.compensateUnfinished();

        assertThat(statusOf(requested, 31)).isEqualTo("COMPENSADA");
        assertThat(statusOf(reserved, 32)).isEqualTo("COMPENSADA");
        assertThat(statusOf(beforeSeat, 33)).isEqualTo("FALLIDA");
        assertThat(ElectoralApiStub.occupied()).isZero();
    }

    // Token y consulta lentos, de 2.9 s cada uno: con electoral-api sano todavía alcanza el tiempo para reservar
    @Test
    void enrollsEvenWhenRenapIsSlow() throws Exception {
        FakeCivilRegistryConfiguration.respondsAfter(cui(44), Duration.ofMillis(5_800));

        assertThat(enroll(44).getStatus()).isEqualTo(201);
    }

    // Lo que ve el ciudadano mientras electoral-api está caído: respuesta inmediata, sin lugar tomado y con su solicitud
    @Test
    void answers503AtOnceWithTheCircuitOpen() throws Exception {
        circuits.circuitBreaker("electoral-api").transitionToOpenState();

        var rejected = enroll(43);

        assertThat(rejected.getStatus()).isEqualTo(503);
        assertThat(rejected.getContentType()).isEqualTo("application/problem+json");
        assertThat(statusOf(requestIdOf(rejected), 43)).isEqualTo("FALLIDA");
        assertThat(ElectoralApiStub.calls("PUT")).isEmpty();
    }

    @Test
    void keepsCompensatingUntilElectoralApiReturns() throws Exception {
        UUID saga = givenInterruptedSaga(41, "LUGAR_RESERVADO");
        ElectoralApiStub.givenReservedSeat(saga.toString());
        ElectoralApiStub.failOnRelease(Failure.UNAVAILABLE);

        recovery.compensateUnfinished();
        assertThat(statusOf(saga, 41)).isEqualTo("COMPENSANDO");
        assertThat(enroll(41).getStatus()).as("no hay dos solicitudes vivas").isEqualTo(409);

        ElectoralApiStub.failOnRelease(Failure.NONE);
        recovery.compensateUnfinished();
        recovery.compensateUnfinished();
        assertThat(statusOf(saga, 41)).isEqualTo("COMPENSADA");
        assertThat(ElectoralApiStub.occupied()).isZero();
        assertThat(enroll(41).getStatus()).isEqualTo(201);
    }

    @Test
    void compensatesTheRestWhenOneSeatCanNeverBeReleased() throws Exception {
        UUID stuck = givenInterruptedSaga(43, "LUGAR_RESERVADO");
        UUID healthy = givenInterruptedSaga(44, "LUGAR_RESERVADO");
        ElectoralApiStub.givenReservedSeat(stuck.toString());
        ElectoralApiStub.givenReservedSeat(healthy.toString());
        ElectoralApiStub.failOnReleaseOf(stuck);

        recovery.compensateUnfinished();

        assertThat(statusOf(stuck, 43)).isEqualTo("COMPENSANDO");
        assertThat(statusOf(healthy, 44)).isEqualTo("COMPENSADA");
        assertThat(ElectoralApiStub.occupied()).isEqualTo(1);
    }

    @Test
    void showsARequestOnlyToItsOwnerAndTheAdministrator() throws Exception {
        enroll(51);
        String id = JsonPath.read(body(get("/enrollment-requests/me", citizen(51))), "$.requestId");

        assertThat(get("/enrollment-requests/" + id, citizen(51)).getStatus()).isEqualTo(200);
        assertThat(get("/enrollment-requests/" + id, ADMIN).getStatus()).isEqualTo(200);
        assertThat(get("/enrollment-requests/" + id, citizen(52)).getStatus()).isEqualTo(404);
        assertThat(get("/enrollment-requests", citizen(51)).getStatus()).isEqualTo(403);
        assertThat(body(get("/enrollment-requests?status=COMPLETADA", ADMIN)))
                .contains(id, "\"citizenAccountId\":51").doesNotContain(cui(51));
        assertThat(body(get("/enrollment-requests?status=COMPENSADA", ADMIN))).isEqualTo("[]");
        assertThat(get("/enrollment-requests?status=OTRO", ADMIN).getStatus()).isEqualTo(400);
        assertThat(get("/enrollment-requests?size=0", ADMIN).getStatus()).isEqualTo(400);
    }

    @Test
    void listsEachRequestWithItsOwnSteps() throws Exception {
        enroll(61);
        enroll(62);

        var requests = body(get("/enrollment-requests", ADMIN));

        assertThat(JsonPath.<List<Integer>>read(requests, "$[*].citizenAccountId")).containsExactlyInAnyOrder(61, 62);
        assertThat(JsonPath.<List<String>>read(requests, "$[0].steps[*].name")).isEqualTo(STEPS);
        assertThat(JsonPath.<List<String>>read(requests, "$[1].steps[*].name")).isEqualTo(STEPS);
    }

    @Test
    void reportsTotalsAndDeclaresWhenTheOccupancyIsMissing() throws Exception {
        enroll(61);
        enroll(62);

        var report = body(get("/enrollments?municipalityCode=0101&size=1", ADMIN));
        assertThat(report).contains("\"totalEnrolled\":2", "\"occupancyKnown\":true", "\"totalCapacity\":10",
                "\"totalAvailable\":8", "\"size\":1");
        assertThat(ElectoralApiStub.calls("GET").getLast().path()).endsWith("/occupancy?municipalityCode=0101");

        ElectoralApiStub.failOnOccupancy(Failure.UNAVAILABLE);
        assertThat(body(get("/enrollments", ADMIN))).contains("\"totalEnrolled\":2", "\"occupancyKnown\":false",
                "\"totalCapacity\":null", "\"totalAvailable\":null");
    }

    @Test
    void acceptsOnlyCitizensToEnrollAndOnlyTheAdministratorToReport() throws Exception {
        assertThat(post("/enrollments", ADMIN).getStatus()).isEqualTo(403);
        assertThat(get("/enrollments", citizen(5)).getStatus()).isEqualTo(403);
        assertThat(mvc.perform(MockMvcRequestBuilders.post(URL + "/enrollments")).andReturn().getResponse().getStatus())
                .isEqualTo(401);
    }

    private void assertPendingThenCompensated(long citizen) throws Exception {
        var pending = enroll(citizen);

        assertThat(pending.getStatus()).isEqualTo(504);
        UUID saga = requestIdOf(pending);
        assertThat(statusOf(saga, citizen)).isEqualTo("COMPENSANDO");
        assertThat(ElectoralApiStub.occupied()).isEqualTo(1);
        recovery.compensateUnfinished();
        assertThat(statusOf(saga, citizen)).isEqualTo("COMPENSADA");
        assertThat(ElectoralApiStub.occupied()).isZero();
        assertThat(countEnrollments()).isZero();
    }

    // Lo que queda en la base si el proceso cae justo después de anotar ese paso
    private UUID givenInterruptedSaga(long citizen, String lastStep) {
        UUID saga = UUID.randomUUID();
        jdbc.sql("""
                INSERT INTO padron.enrollment_sagas (id, election_id, citizen_account_id, status, started_at,
                    expires_at)
                VALUES (:id, :election, :citizen, 'INICIADA', now() - interval '1 minute', now() - interval '48 s')
                """).param("id", saga).param("election", EnrollmentFixtures.ELECTION_ID)
                .param("citizen", citizen).update();
        for (String step : STEPS.subList(0, STEPS.indexOf(lastStep) + 1)) {
            jdbc.sql("INSERT INTO padron.enrollment_saga_steps VALUES (:id, :position, :step, now())")
                    .param("id", saga).param("position", STEPS.indexOf(step)).param("step", step).update();
        }
        return saga;
    }

    private List<Integer> enrollAtOnce(int requests, IntToLongFunction citizenOf) throws Exception {
        var start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(requests)) {
            List<Future<Integer>> results = IntStream.range(0, requests)
                    .mapToObj(n -> pool.submit(() -> {
                        start.await();
                        return enroll(citizenOf.applyAsLong(n)).getStatus();
                    }))
                    .toList();
            start.countDown();
            return results.stream().map(EnrollmentIntegrationTests::join).toList();
        }
    }

    private MockHttpServletResponse enroll(long citizen) throws Exception {
        return post("/enrollments", citizen(citizen));
    }

    private static RequestPostProcessor citizen(long accountId) {
        return TestTokens.citizen(accountId, cui(accountId));
    }

    private MockHttpServletResponse post(String path, RequestPostProcessor token) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post(URL + path).with(token)).andReturn().getResponse();
    }

    private MockHttpServletResponse get(String path, RequestPostProcessor token) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get(URL + path).with(token)).andReturn().getResponse();
    }

    private String statusOf(UUID saga, long citizen) throws Exception {
        return JsonPath.read(body(get("/enrollment-requests/" + saga, citizen(citizen))), "$.status");
    }

    private static UUID requestIdOf(MockHttpServletResponse response) throws Exception {
        return UUID.fromString(JsonPath.read(body(response), "$.requestId"));
    }

    private long countEnrollments() {
        return jdbc.sql("SELECT COUNT(*) FROM padron.enrollments").query(Long.class).single();
    }

    private static String body(MockHttpServletResponse response) throws Exception {
        return response.getContentAsString(StandardCharsets.UTF_8);
    }

    private static Integer join(Future<Integer> future) {
        try {
            return future.get();
        } catch (Exception failure) {
            throw new IllegalStateException(failure);
        }
    }
}
