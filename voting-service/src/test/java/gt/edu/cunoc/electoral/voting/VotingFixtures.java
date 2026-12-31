package gt.edu.cunoc.electoral.voting;

import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;
import gt.edu.cunoc.electoral.voting.core.VotingDay;
import gt.edu.cunoc.electoral.voting.core.port.out.IEnrolledVoterRepository;
import gt.edu.cunoc.electoral.voting.domain.BallotOption;
import gt.edu.cunoc.electoral.voting.domain.ElectionCopy;
import gt.edu.cunoc.electoral.voting.domain.EnrolledVoter;
import gt.edu.cunoc.electoral.voting.domain.Position;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

// Jornada con la que arrancan las pruebas: dos candidaturas a la presidencia y una alcaldía en 0101. Aplica los
// avisos en su propia transacción, igual que el consumidor
@TestComponent
public class VotingFixtures {
    public static final String ELECTION = "GT-2027";
    public static final long ELECTION_ID = 27L;
    private static final long FIRST_ACCOUNT = 5000L;

    private final JdbcClient jdbc;
    private final TransactionTemplate transactions;
    private final VotingDay votingDay;
    private final IEnrolledVoterRepository voters;

    VotingFixtures(JdbcClient jdbc, TransactionTemplate transactions, VotingDay votingDay,
            IEnrolledVoterRepository voters) {
        this.jdbc = jdbc;
        this.transactions = transactions;
        this.votingDay = votingDay;
        this.voters = voters;
    }

    public void openElection(int enrolled) {
        programElection(enrolled);
        transactions.executeWithoutResult(status -> votingDay.open(ELECTION_ID));
    }

    public void programElection(int enrolled) {
        jdbc.sql("""
                TRUNCATE voting.election_copies, voting.ballot_options, voting.enrolled_voters, voting.participations,
                    voting.cast_ballots, voting.ballot_selections, voting.tally_rows, voting.results_publications
                """).update();
        var election = ElectionCopy.programmed(ELECTION_ID, ELECTION, "Elecciones Generales",
                Instant.now().plus(1, ChronoUnit.HOURS));
        var ballot = List.of(
                candidacy(1L, Position.PRESIDENCIA, null, "Ana López", "PAZ"),
                candidacy(2L, Position.PRESIDENCIA, null, "Marta Ruiz", "PVE"),
                candidacy(3L, Position.ALCALDIA, "0101", "Luis Pérez", "PAZ"));
        transactions.executeWithoutResult(status -> votingDay.prepare(election, ballot));
        for (int n = 1; n <= enrolled; n++) {
            voters.saveIfAbsent(new EnrolledVoter(ELECTION_ID, account(n), 1L,
                    new MunicipalityCode("0101")));
        }
    }

    public void closeElection() {
        transactions.executeWithoutResult(status -> votingDay.close(ELECTION_ID));
    }

    public Long optionId(String candidateNames) {
        return jdbc.sql("SELECT id FROM voting.ballot_options WHERE candidate_names = :names")
                .param("names", candidateNames).query(Long.class).single();
    }

    public String ballotForAnaAndLuis() {
        return """
                {"selections": [{"position": "PRESIDENCIA", "optionId": %d}, {"position": "ALCALDIA", "optionId": %d}]}
                """.formatted(optionId("Ana López"), optionId("Luis Pérez"));
    }

    public static String blankBallot() {
        return """
                {"selections": [{"position": "PRESIDENCIA", "blank": true}, {"position": "ALCALDIA", "blank": true}]}
                """;
    }

    public static long account(int n) {
        return FIRST_ACCOUNT + n;
    }

    public static String cui(int n) {
        return String.format("%013d", 4_000_000_000_000L + n);
    }

    private static BallotOption candidacy(Long id, Position position, String municipalityCode, String names,
            String acronym) {
        return BallotOption.copyOf(ELECTION_ID, id, position,
                MunicipalityCode.ofNullable(municipalityCode), names, "Partido " + acronym, acronym);
    }
}
