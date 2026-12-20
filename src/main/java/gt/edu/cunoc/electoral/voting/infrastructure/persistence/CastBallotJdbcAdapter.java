package gt.edu.cunoc.electoral.voting.infrastructure.persistence;

import gt.edu.cunoc.electoral.voting.core.moduleapi.MunicipalityBallots;
import gt.edu.cunoc.electoral.voting.core.moduleapi.TallyCount;
import gt.edu.cunoc.electoral.voting.core.port.out.ICastBallotRepository;
import gt.edu.cunoc.electoral.voting.domain.CastBallot;
import gt.edu.cunoc.electoral.voting.domain.Selection;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// Papeletas emitidas con SQL propio: guardar, reordenar al cerrar y contar
@Component
class CastBallotJdbcAdapter implements ICastBallotRepository {
    private final JdbcClient jdbc;

    CastBallotJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void save(CastBallot ballot) {
        jdbc.sql("""
                INSERT INTO voting.cast_ballots (id, election_id, municipality_code)
                VALUES (:id, :electionId, :municipalityCode)
                """)
            .param("id", ballot.getId())
            .param("electionId", ballot.getElectionId())
            .param("municipalityCode", ballot.getMunicipalityCode())
            .update();
        for (Selection selection : ballot.getSelections()) {
            jdbc.sql("INSERT INTO voting.ballot_selections (ballot_id, position, option_id) "
                    + "VALUES (:ballotId, :position, :optionId)")
                .param("ballotId", ballot.getId())
                .param("position", selection.position().name())
                .param("optionId", selection.optionId())
                .update();
        }
    }

    // La marca va primero: si otra transacción ya la insertó, esta espera su commit y no reescribe de nuevo
    @Override
    public boolean shuffleOnce(Long electionId) {
        int marked = jdbc.sql("""
                INSERT INTO voting.shuffled_elections (election_id) VALUES (:electionId)
                ON CONFLICT ON CONSTRAINT pk_shuffled_elections DO NOTHING
                """).param("electionId", electionId).update();
        if (marked == 0) {
            return false;
        }
        jdbc.sql("""
                CREATE TEMP TABLE shuffled_ballots ON COMMIT DROP AS
                SELECT * FROM voting.cast_ballots WHERE election_id = :electionId
                """).param("electionId", electionId).update();
        jdbc.sql("""
                CREATE TEMP TABLE shuffled_selections ON COMMIT DROP AS
                SELECT s.* FROM voting.ballot_selections s JOIN shuffled_ballots b ON b.id = s.ballot_id
                """).update();
        jdbc.sql("DELETE FROM voting.ballot_selections WHERE ballot_id IN (SELECT id FROM shuffled_ballots)").update();
        jdbc.sql("DELETE FROM voting.cast_ballots WHERE election_id = :electionId")
            .param("electionId", electionId).update();
        jdbc.sql("INSERT INTO voting.cast_ballots SELECT * FROM shuffled_ballots ORDER BY random()").update();
        jdbc.sql("INSERT INTO voting.ballot_selections SELECT * FROM shuffled_selections ORDER BY random()").update();
        return true;
    }

    @Override
    public List<TallyCount> countsOf(Long electionId) {
        return jdbc.sql("""
                SELECT b.municipality_code, s.position, s.option_id IS NULL AS blank, o.candidacy_id,
                       o.candidate_names, o.party_name, o.party_acronym, COUNT(*) AS votes
                FROM voting.cast_ballots b
                JOIN voting.ballot_selections s ON s.ballot_id = b.id
                LEFT JOIN voting.ballot_options o ON o.id = s.option_id
                WHERE b.election_id = :electionId
                GROUP BY b.municipality_code, s.position, s.option_id, o.candidacy_id, o.candidate_names,
                         o.party_name, o.party_acronym
                ORDER BY b.municipality_code, s.position, votes DESC
                """)
            .param("electionId", electionId)
            .query((rs, row) -> new TallyCount(rs.getString("municipality_code"), rs.getString("position"),
                    rs.getBoolean("blank"), rs.getObject("candidacy_id", Long.class),
                    rs.getString("candidate_names"), rs.getString("party_name"), rs.getString("party_acronym"),
                    rs.getLong("votes")))
            .list();
    }

    @Override
    public List<MunicipalityBallots> ballotsByMunicipality(Long electionId) {
        return jdbc.sql("""
                SELECT municipality_code, COUNT(*) AS ballots FROM voting.cast_ballots
                WHERE election_id = :electionId
                GROUP BY municipality_code
                """)
            .param("electionId", electionId)
            .query((rs, row) -> new MunicipalityBallots(rs.getString("municipality_code"), rs.getLong("ballots")))
            .list();
    }
}
