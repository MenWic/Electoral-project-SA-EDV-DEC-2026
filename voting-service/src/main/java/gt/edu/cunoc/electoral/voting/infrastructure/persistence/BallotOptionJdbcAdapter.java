package gt.edu.cunoc.electoral.voting.infrastructure.persistence;

import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;
import gt.edu.cunoc.electoral.voting.core.port.out.IBallotOptionRepository;
import gt.edu.cunoc.electoral.voting.domain.BallotOption;
import gt.edu.cunoc.electoral.voting.domain.Position;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// Copia de la papeleta con SQL propio. ON CONFLICT hace que una copia repetida no duplique opciones
@Component
class BallotOptionJdbcAdapter implements IBallotOptionRepository {
    private final JdbcClient jdbc;
    // JdbcClient no envía lotes, y fila por fila habría un viaje a la base por cada una
    private final NamedParameterJdbcTemplate batchJdbc;

    BallotOptionJdbcAdapter(JdbcClient jdbc, NamedParameterJdbcTemplate batchJdbc) {
        this.jdbc = jdbc;
        this.batchJdbc = batchJdbc;
    }

    @Override
    public void insertMissing(List<BallotOption> options) {
        SqlParameterSource[] batch = options.stream().map(option -> new MapSqlParameterSource()
                .addValue("electionId", option.electionId())
                .addValue("candidacyId", option.candidacyId())
                .addValue("position", option.position().name())
                .addValue("municipalityCode", option.municipalityCode() == null ? null
                        : option.municipalityCode().value())
                .addValue("candidateNames", option.candidateNames())
                .addValue("partyName", option.partyName())
                .addValue("partyAcronym", option.partyAcronym())).toArray(SqlParameterSource[]::new);
        batchJdbc.batchUpdate("""
                INSERT INTO voting.ballot_options (election_id, candidacy_id, position, municipality_code,
                    candidate_names, party_name, party_acronym)
                VALUES (:electionId, :candidacyId, :position, :municipalityCode, :candidateNames, :partyName,
                    :partyAcronym)
                ON CONFLICT ON CONSTRAINT uk_ballot_options_candidacy DO NOTHING
                """, batch);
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
                Position.valueOf(rs.getString("position")),
                MunicipalityCode.ofNullable(rs.getString("municipality_code")),
                rs.getString("candidate_names"), rs.getString("party_name"), rs.getString("party_acronym"));
    }
}
