package gt.edu.cunoc.electoral.padron.infrastructure.persistence;

import gt.edu.cunoc.electoral.padron.core.port.out.IEnrollmentRequestQueryRepository;
import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentRequestDetails;
import gt.edu.cunoc.electoral.padron.domain.SagaStatus;
import gt.edu.cunoc.electoral.padron.domain.SagaStep;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// Lecturas de las solicitudes con SQL propio; los pasos de todas las leídas se piden en una sola consulta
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
            .query(EnrollmentRequestQueryJdbcAdapter::toRow)
            .optional()
            .map(row -> row.withSteps(stepsOf(List.of(row.id())).get(row.id())));
    }

    @Override
    public Optional<EnrollmentRequestDetails> findLatestOf(Long electionId, Long citizenAccountId) {
        return jdbc.sql(SELECT + " AND citizen_account_id = :citizenAccountId ORDER BY started_at DESC, id LIMIT 1")
            .param("electionId", electionId)
            .param("citizenAccountId", citizenAccountId)
            .query(EnrollmentRequestQueryJdbcAdapter::toRow)
            .optional()
            .map(row -> row.withSteps(stepsOf(List.of(row.id())).get(row.id())));
    }

    @Override
    public List<EnrollmentRequestDetails> search(Long electionId, SagaStatus status, int page, int size) {
        List<SagaRow> rows = jdbc.sql(SELECT + """
                  AND (CAST(:status AS text) IS NULL OR status = :status)
                ORDER BY started_at DESC, id
                LIMIT :size OFFSET :offset
                """)
            .param("electionId", electionId)
            .param("status", status == null ? null : status.name())
            .param("size", size)
            .param("offset", (long) page * size)
            .query(EnrollmentRequestQueryJdbcAdapter::toRow)
            .list();
        if (rows.isEmpty()) {
            return List.of();
        }
        var steps = stepsOf(rows.stream().map(SagaRow::id).toList());
        return rows.stream().map(row -> row.withSteps(steps.get(row.id()))).toList();
    }

    private Map<UUID, List<SagaStep>> stepsOf(List<UUID> sagaIds) {
        Map<UUID, List<SagaStep>> steps = new HashMap<>();
        sagaIds.forEach(id -> steps.put(id, new ArrayList<>()));
        jdbc.sql("""
                SELECT saga_id, name, occurred_at FROM padron.enrollment_saga_steps
                WHERE saga_id IN (:sagaIds) ORDER BY saga_id, position
                """)
            .param("sagaIds", sagaIds)
            .query(rs -> {
                steps.get(rs.getObject("saga_id", UUID.class)).add(new SagaStep(
                        SagaStep.Name.valueOf(rs.getString("name")), rs.getTimestamp("occurred_at").toInstant()));
            });
        return steps;
    }

    private static SagaRow toRow(ResultSet rs, int row) throws SQLException {
        return new SagaRow(rs.getObject("id", UUID.class), rs.getLong("citizen_account_id"),
                SagaStatus.valueOf(rs.getString("status")), rs.getString("failure_reason"),
                rs.getTimestamp("started_at").toInstant());
    }

    // Fila de la solicitud antes de unirle sus pasos
    private record SagaRow(UUID id, Long citizenAccountId, SagaStatus status, String failureReason,
            Instant startedAt) {

        EnrollmentRequestDetails withSteps(List<SagaStep> steps) {
            return new EnrollmentRequestDetails(id, citizenAccountId, status, failureReason, startedAt, steps);
        }
    }
}
