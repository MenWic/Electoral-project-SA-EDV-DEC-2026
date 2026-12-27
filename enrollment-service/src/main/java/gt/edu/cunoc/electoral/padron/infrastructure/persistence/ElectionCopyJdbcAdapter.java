package gt.edu.cunoc.electoral.padron.infrastructure.persistence;

import gt.edu.cunoc.electoral.padron.core.port.out.IElectionCopyRepository;
import gt.edu.cunoc.electoral.padron.domain.ElectionCopy;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// Copias de elecciones programadas. Una elección se programa una sola vez: la segunda copia no cambia la primera
@Component
class ElectionCopyJdbcAdapter implements IElectionCopyRepository {
    private final JdbcClient jdbc;

    ElectionCopyJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void saveIfAbsent(ElectionCopy election) {
        jdbc.sql("""
                INSERT INTO padron.election_copies (election_id, code, enrollment_deadline, starts_at)
                VALUES (:electionId, :code, :enrollmentDeadline, :startsAt)
                ON CONFLICT ON CONSTRAINT pk_election_copies DO NOTHING
                """)
            .param("electionId", election.electionId())
            .param("code", election.code())
            .param("enrollmentDeadline", OffsetDateTime.ofInstant(election.enrollmentDeadline(), ZoneOffset.UTC))
            .param("startsAt", OffsetDateTime.ofInstant(election.startsAt(), ZoneOffset.UTC))
            .update();
    }

    // Los códigos se guardan en mayúsculas: "gt-2027" y "GT-2027" son la misma elección
    @Override
    public Optional<ElectionCopy> findByCode(String code) {
        return jdbc.sql("""
                SELECT election_id, code, enrollment_deadline, starts_at
                FROM padron.election_copies WHERE code = upper(:code)
                """)
            .param("code", code)
            .query((rs, row) -> new ElectionCopy(rs.getLong("election_id"), rs.getString("code"),
                    rs.getTimestamp("enrollment_deadline").toInstant(), rs.getTimestamp("starts_at").toInstant()))
            .optional();
    }
}
