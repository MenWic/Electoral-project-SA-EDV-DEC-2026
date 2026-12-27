package gt.edu.cunoc.electoral.padron.infrastructure.persistence;

import gt.edu.cunoc.electoral.padron.core.port.out.IEnrollmentRequestQueryRepository;
import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentRequestDetails;
import gt.edu.cunoc.electoral.padron.domain.SagaStatus;
import gt.edu.cunoc.electoral.padron.domain.SagaStep;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// Lecturas de las solicitudes con SQL propio; los pasos se piden aparte, porque se muestran pocas a la vez
@Component
class EnrollmentRequestQueryJdbcAdapter implements IEnrollmentRequestQueryRepository {
    private static final String SELECT = """
            SELECT id, citizen_account_id, status, failure_reason, started_at
            FROM padron.enrollment_sagas
            WHERE election_id = :electionId
            """;

    private final JdbcClient jdbc;

    EnrollmentRequestQueryJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<EnrollmentRequestDetails> findById(Long electionId, UUID requestId) {
        return jdbc.sql(SELECT + " AND id = :id")
            .param("electionId", electionId)
            .param("id", requestId)
            .query(this::toDetails)
            .optional();
    }

    @Override
    public Optional<EnrollmentRequestDetails> findLatestOf(Long electionId, Long citizenAccountId) {
        return jdbc.sql(SELECT + " AND citizen_account_id = :citizenAccountId ORDER BY started_at DESC, id LIMIT 1")
            .param("electionId", electionId)
            .param("citizenAccountId", citizenAccountId)
            .query(this::toDetails)
            .optional();
    }

    @Override
    public List<EnrollmentRequestDetails> search(Long electionId, SagaStatus status, int page, int size) {
        return jdbc.sql(SELECT + """
                  AND (CAST(:status AS text) IS NULL OR status = :status)
                ORDER BY started_at DESC, id
                LIMIT :size OFFSET :offset
                """)
            .param("electionId", electionId)
            .param("status", status == null ? null : status.name())
            .param("size", size)
            .param("offset", (long) page * size)
            .query(this::toDetails)
            .list();
    }

    private EnrollmentRequestDetails toDetails(ResultSet rs, int row) throws SQLException {
        UUID id = rs.getObject("id", UUID.class);
        return new EnrollmentRequestDetails(id, rs.getLong("citizen_account_id"),
                SagaStatus.valueOf(rs.getString("status")), rs.getString("failure_reason"),
                rs.getTimestamp("started_at").toInstant(), stepsOf(id));
    }

    private List<SagaStep> stepsOf(UUID id) {
        return jdbc.sql("""
                SELECT name, occurred_at FROM padron.enrollment_saga_steps
                WHERE saga_id = :id ORDER BY position
                """)
            .param("id", id)
            .query((rs, row) -> new SagaStep(SagaStep.Name.valueOf(rs.getString("name")),
                    rs.getTimestamp("occurred_at").toInstant()))
            .list();
    }
}
