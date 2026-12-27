package gt.edu.cunoc.electoral.voting.infrastructure.persistence;

import gt.edu.cunoc.electoral.voting.core.port.out.ITallyRowRepository;
import gt.edu.cunoc.electoral.voting.domain.Position;
import gt.edu.cunoc.electoral.voting.domain.TallyRow;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// Filas del escrutinio con SQL propio
@Component
class TallyRowJdbcAdapter implements ITallyRowRepository {
    private final JdbcClient jdbc;

    TallyRowJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void insertAll(Long electionId, List<TallyRow> rows) {
        rows.forEach(row -> jdbc.sql("""
                INSERT INTO voting.tally_rows (election_id, municipality_code, position, candidacy_id,
                    candidate_names, party_name, party_acronym, votes)
                VALUES (:electionId, :municipalityCode, :position, :candidacyId, :candidateNames, :partyName,
                    :partyAcronym, :votes)
                """)
            .param("electionId", electionId)
            .param("municipalityCode", row.municipalityCode())
            .param("position", row.position().name())
            .param("candidacyId", row.candidacyId())
            .param("candidateNames", row.candidateNames())
            .param("partyName", row.partyName())
            .param("partyAcronym", row.partyAcronym())
            .param("votes", row.votes())
            .update());
    }

    @Override
    public List<TallyRow> rowsOf(Long electionId) {
        return jdbc.sql("""
                SELECT municipality_code, position, candidacy_id, candidate_names, party_name, party_acronym, votes
                FROM voting.tally_rows WHERE election_id = :electionId
                ORDER BY municipality_code, position, id
                """)
            .param("electionId", electionId)
            .query((rs, row) -> new TallyRow(rs.getString("municipality_code"),
                    Position.valueOf(rs.getString("position")), rs.getObject("candidacy_id", Long.class),
                    rs.getString("candidate_names"), rs.getString("party_name"), rs.getString("party_acronym"),
                    rs.getLong("votes")))
            .list();
    }
}
