package gt.edu.cunoc.electoral.voting.infrastructure.persistence;

import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;
import gt.edu.cunoc.electoral.voting.core.port.out.ITallyRowRepository;
import gt.edu.cunoc.electoral.voting.domain.Position;
import gt.edu.cunoc.electoral.voting.domain.TallyRow;
import java.util.List;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// Filas del escrutinio con SQL propio
@Component
class TallyRowJdbcAdapter implements ITallyRowRepository {
    private final JdbcClient jdbc;
    // JdbcClient no envía lotes, y fila por fila habría un viaje a la base por cada una
    private final NamedParameterJdbcTemplate batchJdbc;

    TallyRowJdbcAdapter(JdbcClient jdbc, NamedParameterJdbcTemplate batchJdbc) {
        this.jdbc = jdbc;
        this.batchJdbc = batchJdbc;
    }

    @Override
    public void insertAll(Long electionId, List<TallyRow> rows) {
        SqlParameterSource[] batch = rows.stream().map(row -> new MapSqlParameterSource()
                .addValue("electionId", electionId)
                .addValue("municipalityCode", row.municipalityCode().value())
                .addValue("position", row.position().name())
                .addValue("candidacyId", row.candidacyId())
                .addValue("candidateNames", row.candidateNames())
                .addValue("partyName", row.partyName())
                .addValue("partyAcronym", row.partyAcronym())
                .addValue("votes", row.votes())).toArray(SqlParameterSource[]::new);
        batchJdbc.batchUpdate("""
                INSERT INTO voting.tally_rows (election_id, municipality_code, position, candidacy_id,
                    candidate_names, party_name, party_acronym, votes)
                VALUES (:electionId, :municipalityCode, :position, :candidacyId, :candidateNames, :partyName,
                    :partyAcronym, :votes)
                """, batch);
    }

    @Override
    public List<TallyRow> rowsOf(Long electionId) {
        return jdbc.sql("""
                SELECT municipality_code, position, candidacy_id, candidate_names, party_name, party_acronym, votes
                FROM voting.tally_rows WHERE election_id = :electionId
                ORDER BY municipality_code, position, id
                """)
            .param("electionId", electionId)
            .query((rs, row) -> new TallyRow(new MunicipalityCode(rs.getString("municipality_code")),
                    Position.valueOf(rs.getString("position")), rs.getObject("candidacy_id", Long.class),
                    rs.getString("candidate_names"), rs.getString("party_name"), rs.getString("party_acronym"),
                    rs.getLong("votes")))
            .list();
    }
}
