package gt.edu.cunoc.electoral.voting;

import static gt.edu.cunoc.electoral.voting.VotingFixtures.ELECTION;
import static gt.edu.cunoc.electoral.voting.VotingFixtures.ELECTION_ID;
import static gt.edu.cunoc.electoral.voting.VotingFixtures.account;
import static gt.edu.cunoc.electoral.voting.VotingFixtures.blankBallot;
import static gt.edu.cunoc.electoral.voting.VotingFixtures.cui;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import gt.edu.cunoc.electoral.TestTokens;
import gt.edu.cunoc.electoral.TestcontainersConfiguration;
import gt.edu.cunoc.electoral.voting.core.port.out.ICastBallotRepository;
import gt.edu.cunoc.electoral.voting.core.port.out.IElectionCopyRepository;
import gt.edu.cunoc.electoral.voting.core.readmodel.TallyCount;
import gt.edu.cunoc.electoral.voting.domain.Position;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

// Protege la papeleta única bajo concurrencia, el orden entre votos y cierre, y el secreto del voto (esquema, logs,
// eventos y xmin tras el cierre)
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, VotingFixtures.class})
@ExtendWith(OutputCaptureExtension.class)
class VotingIntegrationTests {
    private static final int ENROLLED = 40;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private TransactionTemplate transactions;

    @Autowired
    private VotingFixtures fixtures;

    @Autowired
    private ICastBallotRepository ballots;

    @Autowired
    private IElectionCopyRepository elections;

    private String validBallot;

    @BeforeEach
    void openElectionWithEnrolledCitizens() {
        fixtures.openElection(ENROLLED);
        validBallot = fixtures.ballotForAnaAndLuis();
    }

    @Test
    void showsPresidentialCandidatesAndTheMayorsOfTheVotersMunicipality() throws Exception {
        var ballot = myBallot(1);

        assertThat(ballot.getStatus()).isEqualTo(200);
        assertThat(ballot.getContentAsString()).contains("\"municipalityCode\":\"0101\"", "Ana López", "Marta Ruiz",
                "Luis Pérez");
        assertThat(myBallot(ENROLLED + 1).getStatus()).isEqualTo(422);
    }

    @Test
    void acceptsOneBallotWhenTheSameCitizenVotesTenTimesAtOnce() throws Exception {
        var start = new CountDownLatch(1);

        List<Integer> statuses = new ArrayList<>();
        try (var pool = Executors.newFixedThreadPool(10)) {
            List<Future<Integer>> votes = IntStream.range(0, 10)
                    .mapToObj(n -> pool.submit(() -> {
                        start.await();
                        return vote(1, validBallot);
                    }))
                    .toList();
            start.countDown();
            for (Future<Integer> vote : votes) {
                statuses.add(vote.get());
            }
        }

        assertThat(statuses).filteredOn(status -> status == 201).hasSize(1);
        assertThat(statuses).filteredOn(status -> status == 409).hasSize(9);
        assertThat(count("voting.participations")).isEqualTo(1);
        assertThat(count("voting.cast_ballots")).isEqualTo(1);
        assertThat(count("voting.ballot_selections")).isEqualTo(2);
    }

    @Test
    void countsExactlyTheAcceptedVotesWhenTheElectionClosesWhileCitizensVote() throws Exception {
        List<Integer> statuses = new ArrayList<>();
        try (var pool = Executors.newFixedThreadPool(8)) {
            List<Future<Integer>> votes = new ArrayList<>();
            for (int n = 1; n < ENROLLED / 2; n++) {
                int voter = n;
                votes.add(pool.submit(() -> vote(voter, validBallot)));
            }
            votes.getFirst().get();
            Future<?> closing = pool.submit(fixtures::closeElection);
            for (int n = ENROLLED / 2; n < ENROLLED; n++) {
                int voter = n;
                votes.add(pool.submit(() -> vote(voter, validBallot)));
            }
            closing.get();
            votes.add(pool.submit(() -> vote(ENROLLED, validBallot)));
            for (Future<Integer> vote : votes) {
                statuses.add(vote.get());
            }
        }

        long accepted = statuses.stream().filter(status -> status == 201).count();
        assertThat(statuses).containsOnly(201, 409);
        assertThat(accepted).isBetween(1L, ENROLLED - 1L);
        assertThat(count("voting.participations")).isEqualTo(accepted);
        assertThat(count("voting.cast_ballots")).isEqualTo(accepted);
        assertThat(jdbc.sql("SELECT SUM(votes) FROM voting.tally_rows WHERE position = 'PRESIDENCIA'")
                .query(Long.class).single()).isEqualTo(accepted);
    }

    @Test
    void closingWaitsForTheVoteInProgress() throws Exception {
        try (var pool = Executors.newSingleThreadExecutor()) {
            Future<?> closing = transactions.execute(status -> {
                elections.findByCodeForShare(ELECTION);
                Future<?> waiting = pool.submit(fixtures::closeElection);
                assertThatThrownBy(() -> waiting.get(500, TimeUnit.MILLISECONDS))
                        .isInstanceOf(TimeoutException.class);
                return waiting;
            });
            closing.get();
        }

        assertThat(vote(1, validBallot)).isEqualTo(409);
    }

    @Test
    void rejectsVotesAfterTheClosingTimeEvenIfTheClosingNoticeHasNotArrived() throws Exception {
        jdbc.sql("UPDATE voting.election_copies SET closes_at = now()").update();

        assertThat(vote(1, validBallot)).isEqualTo(409);
        assertThat(count("voting.participations")).isZero();
    }

    @Test
    void rejectsIncompleteBallotsAndNonEnrolledCitizensWithoutStoringAnything() throws Exception {
        assertThat(vote(1, """
                {"selections": [{"position": "PRESIDENCIA", "blank": true}]}
                """)).isEqualTo(422);
        assertThat(vote(1, """
                {"selections": [{"position": "PRESIDENCIA", "optionId": %d}, {"position": "ALCALDIA", "blank": true}]}
                """.formatted(fixtures.optionId("Luis Pérez")))).isEqualTo(422);
        assertThat(vote(ENROLLED + 1, validBallot)).isEqualTo(422);

        assertThat(count("voting.participations")).isZero();
        assertThat(count("voting.cast_ballots")).isZero();
    }

    @Test
    void neitherTheResponseNorTheLogsNorTheEventsRevealThatSomeoneVoted(CapturedOutput output) throws Exception {
        long eventsBefore = count("messaging.outbox_events");
        int logBefore = output.getAll().length();

        var response = send(2, validBallot);

        assertThat(response.getStatus()).isEqualTo(201);
        assertThat(response.getContentAsString()).isEmpty();
        assertThat(response.getHeader("Location")).isNull();
        assertThat(output.getAll().substring(logBefore)).doesNotContain(ELECTION, cui(2), "/votes",
                String.valueOf(account(2)), jdbc.sql("SELECT id::text FROM voting.cast_ballots").query(String.class)
                        .single());
        assertThat(count("messaging.outbox_events")).isEqualTo(eventsBefore);
    }

    @Test
    void ballotTablesHaveNoColumnThatPointsToTheCitizenTheTableOrTheTime() {
        List<String> columns = jdbc.sql("""
                SELECT table_name || '.' || column_name FROM information_schema.columns
                WHERE table_schema = 'voting' AND table_name IN ('cast_ballots', 'ballot_selections', 'participations')
                """).query(String.class).list();

        assertThat(columns).containsExactlyInAnyOrder("cast_ballots.id", "cast_ballots.election_id",
                "cast_ballots.municipality_code", "ballot_selections.ballot_id", "ballot_selections.position",
                "ballot_selections.option_id", "participations.election_id", "participations.citizen_account_id",
                "participations.table_id");
    }

    @Test
    void aDatabaseErrorDoesNotSayWhichCitizenVoted() throws Exception {
        vote(3, validBallot);

        assertThatThrownBy(() -> jdbc.sql("INSERT INTO voting.participations SELECT * FROM voting.participations")
                .update()).isInstanceOf(DuplicateKeyException.class)
                .hasMessageContaining("pk_participations")
                .hasMessageNotContaining(String.valueOf(account(3)));
    }

    @Test
    void closingShufflesTheBallotsSoTheyNoLongerShareATransactionWithTheirVoter() throws Exception {
        vote(1, validBallot);
        vote(2, blankBallot());
        assertThat(ballotsSharingTransactionWithAVoter()).isEqualTo(2);

        fixtures.closeElection();

        assertThat(ballotsSharingTransactionWithAVoter()).isZero();
        assertThat(ballots.countsOf(ELECTION_ID))
                .extracting(TallyCount::position, TallyCount::optionId, TallyCount::votes)
                .containsExactlyInAnyOrder(
                        tuple(Position.PRESIDENCIA, fixtures.optionId("Ana López"), 1L),
                        tuple(Position.PRESIDENCIA, null, 1L),
                        tuple(Position.ALCALDIA, fixtures.optionId("Luis Pérez"), 1L),
                        tuple(Position.ALCALDIA, null, 1L));
    }

    private long ballotsSharingTransactionWithAVoter() {
        return jdbc.sql("""
                SELECT COUNT(*) FROM voting.cast_ballots b
                WHERE EXISTS (SELECT 1 FROM voting.participations p WHERE p.xmin = b.xmin)
                """).query(Long.class).single();
    }

    private long count(String table) {
        return jdbc.sql("SELECT COUNT(*) FROM " + table).query(Long.class).single();
    }

    private int vote(int voter, String ballot) throws Exception {
        return send(voter, ballot).getStatus();
    }

    private MockHttpServletResponse send(int voter, String ballot) throws Exception {
        return mvc.perform(post("/api/v1/elections/" + ELECTION + "/votes")
                .with(TestTokens.citizen(account(voter), cui(voter)))
                .contentType(MediaType.APPLICATION_JSON).content(ballot)).andReturn().getResponse();
    }

    private MockHttpServletResponse myBallot(int voter) throws Exception {
        var response = mvc.perform(get("/api/v1/elections/" + ELECTION + "/ballot")
                .with(TestTokens.citizen(account(voter), cui(voter)))).andReturn().getResponse();
        response.setCharacterEncoding("UTF-8");
        return response;
    }
}
