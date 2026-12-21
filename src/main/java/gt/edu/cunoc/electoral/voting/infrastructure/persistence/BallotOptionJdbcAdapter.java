package gt.edu.cunoc.electoral.voting.infrastructure.persistence;

import gt.edu.cunoc.electoral.voting.core.port.out.IBallotOptionRepository;
import gt.edu.cunoc.electoral.voting.domain.BallotOption;
import gt.edu.cunoc.electoral.voting.domain.Position;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// Copia de la papeleta con SQL propio. ON CONFLICT hace que una copia repetida no duplique opciones
@Component
class BallotOptionJdbcAdapter implements IBallotOptionRepository {
    private final JdbcClient jdbc;

    BallotOptionJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean existsFor(Long electionId) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM voting.ballot_options WHERE election_id = :electionId)")
            .param("electionId", electionId)
            .query(Boolean.class)
            .single();
    }

    @Override
    public void insertMissing(List<BallotOption> options) {
        options.forEach(option -> jdbc.sql("""
                INSERT INTO voting.ballot_options (election_id, candidacy_id, position, municipality_code,
                    candidate_names, party_name, party_acronym)
                VALUES (:electionId, :candidacyId, :position, :municipalityCode, :candidateNames, :partyName,
                    :partyAcronym)
                ON CONFLICT ON CONSTRAINT uk_ballot_options_candidacy DO NOTHING
                """)
            .param("electionId", option.electionId())
            .param("candidacyId", option.candidacyId())
            .param("position", option.position().name())
            .param("municipalityCode", option.municipalityCode())
            .param("candidateNames", option.candidateNames())
            .param("partyName", option.partyName())
            .param("partyAcronym", option.partyAcronym())
            .update());
    }

    @Override
    public List<BallotOption> ballotOf(Long electionId, String municipalityCode) {
        return jdbc.sql("""
                SELECT * FROM voting.ballot_options
                WHERE election_id = :electionId
                  AND (position = 'PRESIDENCIA' OR municipality_code = :municipalityCode)
                ORDER BY position DESC, party_acronym, id
                """)
            .param("electionId", electionId)
            .param("municipalityCode", municipalityCode)
            .query(BallotOptionJdbcAdapter::toOption)
            .list();
    }

    @Override
    public List<BallotOption> allOf(Long electionId) {
        return jdbc.sql("SELECT * FROM voting.ballot_options WHERE election_id = :electionId ORDER BY id")
            .param("electionId", electionId)
            .query(BallotOptionJdbcAdapter::toOption)
            .list();
    }

    private static BallotOption toOption(ResultSet rs, int row) throws SQLException {
        return new BallotOption(rs.getLong("id"), rs.getLong("election_id"), rs.getLong("candidacy_id"),
                Position.valueOf(rs.getString("position")), rs.getString("municipality_code"),
                rs.getString("candidate_names"), rs.getString("party_name"), rs.getString("party_acronym"));
    }
}
