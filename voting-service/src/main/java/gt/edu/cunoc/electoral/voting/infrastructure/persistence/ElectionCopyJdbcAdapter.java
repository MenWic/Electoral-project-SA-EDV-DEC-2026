package gt.edu.cunoc.electoral.voting.infrastructure.persistence;

import gt.edu.cunoc.electoral.voting.core.port.out.IElectionCopyRepository;
import gt.edu.cunoc.electoral.voting.domain.ElectionCopy;
import gt.edu.cunoc.electoral.voting.domain.ElectionStatus;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// Copias de elecciones con SQL propio. Los bloqueos de esta fila ordenan los votos frente al cierre
@Component
class ElectionCopyJdbcAdapter implements IElectionCopyRepository {
    private static final String BY_CODE = """
            SELECT election_id, code, name, closes_at, status FROM voting.election_copies WHERE code = upper(:code)
            """;

    private final JdbcClient jdbc;

    ElectionCopyJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void saveIfAbsent(ElectionCopy election) {
        jdbc.sql("""
                INSERT INTO voting.election_copies (election_id, code, name, closes_at, status)
                VALUES (:electionId, :code, :name, :closesAt, :status)
                ON CONFLICT ON CONSTRAINT pk_election_copies DO NOTHING
                """)
            .param("electionId", election.getElectionId())
            .param("code", election.getCode())
            .param("name", election.getName())
            .param("closesAt", OffsetDateTime.ofInstant(election.getClosesAt(), ZoneOffset.UTC))
            .param("status", election.getStatus().name())
            .update();
    }

    @Override
    public void updateStatus(ElectionCopy election) {
        jdbc.sql("UPDATE voting.election_copies SET status = :status WHERE election_id = :electionId")
            .param("status", election.getStatus().name())
            .param("electionId", election.getElectionId())
            .update();
    }

    @Override
    public Optional<ElectionCopy> findByCode(String code) {
        return findByCode(code, "");
    }

    @Override
    public Optional<ElectionCopy> findByCodeForShare(String code) {
        return findByCode(code, "FOR SHARE");
    }

    @Override
    public Optional<ElectionCopy> findByCodeForUpdate(String code) {
        return findByCode(code, "FOR UPDATE");
    }

    @Override
    public Optional<ElectionCopy> findByIdForUpdate(Long electionId) {
        return jdbc.sql("""
                SELECT election_id, code, name, closes_at, status FROM voting.election_copies
                WHERE election_id = :electionId FOR UPDATE
                """)
            .param("electionId", electionId)
            .query(ElectionCopyJdbcAdapter::toCopy)
            .optional();
    }

    private Optional<ElectionCopy> findByCode(String code, String lock) {
        return jdbc.sql(BY_CODE + lock).param("code", code).query(ElectionCopyJdbcAdapter::toCopy).optional();
    }

    private static ElectionCopy toCopy(ResultSet rs, int row) throws SQLException {
        return new ElectionCopy(rs.getLong("election_id"), rs.getString("code"), rs.getString("name"),
                rs.getTimestamp("closes_at").toInstant(), ElectionStatus.valueOf(rs.getString("status")));
    }
}
