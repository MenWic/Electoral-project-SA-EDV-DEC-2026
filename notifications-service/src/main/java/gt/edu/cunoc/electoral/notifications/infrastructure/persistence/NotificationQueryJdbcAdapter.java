package gt.edu.cunoc.electoral.notifications.infrastructure.persistence;

import gt.edu.cunoc.electoral.notifications.usecases.listnotifications.core.ListNotificationsQuery;
import gt.edu.cunoc.electoral.notifications.usecases.listnotifications.core.NotificationResult;
import gt.edu.cunoc.electoral.notifications.usecases.listnotifications.core.port.out.INotificationQueryRepository;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

// Lectura del registro de notificaciones; el id desempata avisos creados en el mismo instante
@Repository
class NotificationQueryJdbcAdapter implements INotificationQueryRepository {
    private final JdbcClient jdbc;

    NotificationQueryJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<NotificationResult> list(ListNotificationsQuery query, boolean ascending) {
        String order = ascending ? "created_at ASC, id ASC" : "created_at DESC, id DESC";
        return jdbc.sql("""
                SELECT id, recipient, subject, kind, reference_id, status, attempts, failure_reason,
                       created_at, last_attempt_at, next_attempt_at
                  FROM notifications.notifications
                 WHERE status = COALESCE(:status, status) AND kind = COALESCE(:kind, kind)
                 ORDER BY %s LIMIT :size OFFSET :offset
                """.formatted(order))
                .param("status", query.status() == null ? null : query.status().name())
                .param("kind", query.kind() == null ? null : query.kind().name())
                .param("size", query.size())
                .param("offset", (long) query.page() * query.size())
                .query(NotificationResult.class).list();
    }
}
