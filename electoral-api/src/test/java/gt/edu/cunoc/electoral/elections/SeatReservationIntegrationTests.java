package gt.edu.cunoc.electoral.elections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import gt.edu.cunoc.electoral.TestcontainersConfiguration;
import gt.edu.cunoc.electoral.elections.core.exception.MunicipalityWithoutTablesException;
import gt.edu.cunoc.electoral.elections.core.exception.NoSeatsAvailableException;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionOperationNotAllowedException;
import gt.edu.cunoc.electoral.elections.core.readmodel.OccupancyFilter;
import gt.edu.cunoc.electoral.elections.core.readmodel.OccupancySummary;
import gt.edu.cunoc.electoral.elections.domain.SeatReservationReleasedException;
import gt.edu.cunoc.electoral.elections.usecases.getoccupancysummary.core.GetOccupancySummaryQuery;
import gt.edu.cunoc.electoral.elections.usecases.getoccupancysummary.core.GetOccupancySummaryUseCase;
import gt.edu.cunoc.electoral.elections.usecases.releaseseat.core.ReleaseSeatCommand;
import gt.edu.cunoc.electoral.elections.usecases.releaseseat.core.ReleaseSeatUseCase;
import gt.edu.cunoc.electoral.elections.usecases.reserveseat.core.ReserveSeatCommand;
import gt.edu.cunoc.electoral.elections.usecases.reserveseat.core.ReserveSeatResult;
import gt.edu.cunoc.electoral.elections.usecases.reserveseat.core.ReserveSeatUseCase;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;

// Cupo de las mesas contra PostgreSQL real: reservas simultáneas, repetidas, tardías y liberaciones
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class SeatReservationIntegrationTests {
    private static final String MUNICIPALITY = "0101";

    @Autowired
    private ReserveSeatUseCase reserveSeat;

    @Autowired
    private ReleaseSeatUseCase releaseSeat;

    @Autowired
    private GetOccupancySummaryUseCase occupancySummary;

    @Autowired
    private JdbcClient jdbc;

    private Long electionId;

    @BeforeEach
    void startWithoutElections() {
        jdbc.sql("TRUNCATE elections.elections CASCADE").update();
        electionId = givenProgrammedElection();
    }

    @Test
    void assignsExactlyTheAvailableSeatsOfOneTable() {
        givenTables(1, 10);

        var assigned = reserveAtTheSameTime(newSagas(50));

        assertThat(assigned).hasSize(10);
        assertThat(occupiedSeats()).containsExactly(10);
    }

    @Test
    void assignsExactlyTheAvailableSeatsAcrossSeveralTables() {
        givenTables(5, 2);

        var assigned = reserveAtTheSameTime(newSagas(50));

        assertThat(assigned).hasSize(10);
        assertThat(occupiedSeats()).containsExactly(2, 2, 2, 2, 2);
    }

    @Test
    void neverRejectsWhileASeatIsLeft() {
        givenTables(5, 10);

        var assigned = reserveAtTheSameTime(newSagas(50));

        assertThat(assigned).hasSize(50);
        assertThat(occupiedSeats()).containsExactly(10, 10, 10, 10, 10);
    }

    @Test
    void theSameReservationTakesOneSeatEvenWhenRepeatedAtTheSameTime() {
        givenTables(3, 10);
        UUID saga = UUID.randomUUID();

        var assigned = reserveAtTheSameTime(Stream.generate(() -> saga).limit(10).toList());

        assertThat(assigned).hasSize(10);
        assertThat(assigned.stream().map(ReserveSeatResult::tableId).distinct()).hasSize(1);
        assertThat(occupiedSeats().stream().mapToInt(Integer::intValue).sum()).isEqualTo(1);
    }

    @Test
    void theOwnerOfTheLastSeatGetsItsTableAgain() {
        givenTables(1, 1);
        UUID saga = UUID.randomUUID();
        var first = reserve(saga);

        assertThat(reserve(saga)).isEqualTo(first);
    }

    @Test
    void releasingTwiceFreesOneSeat() {
        givenTables(1, 10);
        UUID saga = UUID.randomUUID();
        reserve(saga);
        reserve(UUID.randomUUID());

        releaseSeat.execute(new ReleaseSeatCommand(saga));
        releaseSeat.execute(new ReleaseSeatCommand(saga));

        assertThat(occupiedSeats()).containsExactly(1);
    }

    @Test
    void rejectsTheReservationThatArrivesAfterItsRelease() {
        givenTables(1, 10);
        UUID saga = UUID.randomUUID();
        releaseSeat.execute(new ReleaseSeatCommand(saga));

        assertThatThrownBy(() -> reserve(saga)).isInstanceOf(SeatReservationReleasedException.class);
        assertThat(occupiedSeats()).containsExactly(0);
    }

    @Test
    void aReleaseAtTheSameTimeAsItsReservationLeavesNoSeatTaken() {
        givenTables(1, 50);
        List<UUID> sagas = newSagas(25);

        runAtTheSameTime(sagas.stream().<Supplier<Boolean>>mapMulti((saga, tasks) -> {
            tasks.accept(() -> tryToReserve(saga).isPresent());
            tasks.accept(() -> {
                releaseSeat.execute(new ReleaseSeatCommand(saga));
                return true;
            });
        }).toList());

        assertThat(occupiedSeats()).containsExactly(0);
    }

    @Test
    void releasesAfterTheEnrollmentDeadline() {
        givenTables(1, 10);
        UUID saga = UUID.randomUUID();
        reserve(saga);
        givenStatus("ABIERTA");

        releaseSeat.execute(new ReleaseSeatCommand(saga));

        assertThat(occupiedSeats()).containsExactly(0);
    }

    @Test
    void rejectsReservationsOutsideTheProgrammedPhase() {
        givenTables(1, 10);
        givenStatus("ABIERTA");

        assertThatThrownBy(() -> reserve(UUID.randomUUID()))
                .isInstanceOf(ElectionOperationNotAllowedException.class);
        assertThat(occupiedSeats()).containsExactly(0);
    }

    @Test
    void rejectsAMunicipalityWithoutTables() {
        givenTables(1, 10);
        var elsewhere = new ReserveSeatCommand(UUID.randomUUID(), electionId, "0901");

        assertThatThrownBy(() -> reserveSeat.execute(elsewhere))
                .isInstanceOf(MunicipalityWithoutTablesException.class);
    }

    @Test
    void countsReservedSeatsAsOccupiedInTheSummary() {
        givenTables(2, 10);
        reserve(UUID.randomUUID());

        assertThat(occupancyWith(new OccupancyFilter(null, null, null, null)))
                .isEqualTo(new OccupancySummary(20, 1));
        assertThat(occupancyWith(new OccupancyFilter("01", MUNICIPALITY, "c-1", null)).available()).isEqualTo(19);
        assertThat(occupancyWith(new OccupancyFilter(null, "0901", null, null)))
                .isEqualTo(new OccupancySummary(0, 0));
    }

    @Test
    void theDatabaseRejectsAnOccupancyAboveTheCapacity() {
        givenTables(1, 1);

        assertThatThrownBy(() -> jdbc.sql("UPDATE elections.voting_tables SET occupied = 2").update())
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_voting_tables_occupied");
    }

    private Long givenProgrammedElection() {
        return jdbc.sql("""
                INSERT INTO elections.elections (code, name, status, party_deadline, candidacy_deadline,
                    enrollment_deadline, starts_at, closes_at)
                VALUES ('GT-2027', 'Generales 2027', 'PROGRAMADA', now() - interval '3 days', now() - interval '2 days',
                    now() + interval '10 days', now() + interval '20 days', now() + interval '21 days')
                RETURNING id
                """).query(Long.class).single();
    }

    private void givenTables(int tables, int capacity) {
        Long centerId = jdbc.sql("""
                INSERT INTO elections.voting_centers (election_id, code, name, address, department_code,
                    municipality_code)
                VALUES (:electionId, 'C-1', 'Escuela Central', '6a avenida, zona 1', '01', :municipality)
                RETURNING id
                """).param("electionId", electionId).param("municipality", MUNICIPALITY).query(Long.class).single();
        jdbc.sql("""
                INSERT INTO elections.voting_tables (center_id, code, capacity)
                SELECT :centerId, 'M-' || n, :capacity FROM generate_series(1, :tables) AS n
                """).param("centerId", centerId).param("capacity", capacity).param("tables", tables).update();
    }

    private void givenStatus(String status) {
        jdbc.sql("UPDATE elections.elections SET status = :status").param("status", status).update();
    }

    private ReserveSeatResult reserve(UUID saga) {
        return reserveSeat.execute(new ReserveSeatCommand(saga, electionId, MUNICIPALITY));
    }

    private OccupancySummary occupancyWith(OccupancyFilter filter) {
        return occupancySummary.execute(new GetOccupancySummaryQuery(electionId, filter));
    }

    private Optional<ReserveSeatResult> tryToReserve(UUID saga) {
        try {
            return Optional.of(reserve(saga));
        } catch (NoSeatsAvailableException | SeatReservationReleasedException rejected) {
            return Optional.empty();
        }
    }

    private List<ReserveSeatResult> reserveAtTheSameTime(List<UUID> sagas) {
        return runAtTheSameTime(sagas.stream()
                .<Supplier<Optional<ReserveSeatResult>>>map(saga -> () -> tryToReserve(saga)).toList())
                .stream().flatMap(Optional::stream).toList();
    }

    private static <T> List<T> runAtTheSameTime(List<Supplier<T>> tasks) {
        var start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(25)) {
            List<Future<T>> results = tasks.stream().map(task -> pool.submit(() -> {
                start.await();
                return task.get();
            })).toList();
            start.countDown();
            return results.stream().map(SeatReservationIntegrationTests::join).toList();
        }
    }

    private static <T> T join(Future<T> future) {
        try {
            return future.get();
        } catch (Exception failure) {
            throw new IllegalStateException(failure);
        }
    }

    private static List<UUID> newSagas(int amount) {
        return IntStream.range(0, amount).mapToObj(n -> UUID.randomUUID()).toList();
    }

    private List<Integer> occupiedSeats() {
        return jdbc.sql("SELECT occupied FROM elections.voting_tables ORDER BY code").query(Integer.class).list();
    }
}
