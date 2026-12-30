package gt.edu.cunoc.electoral.notifications.infrastructure.persistence;

import gt.edu.cunoc.electoral.notifications.core.port.out.INotificationRepository;
import gt.edu.cunoc.electoral.notifications.domain.Notification;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

// Adaptador de salida: guarda la notificación en la transacción del evento o, al enviarla, en una propia
@Repository
class NotificationPersistenceAdapter implements INotificationRepository {
    private final NotificationJpaRepository repository;
    private final JdbcClient jdbc;

    NotificationPersistenceAdapter(NotificationJpaRepository repository, JdbcClient jdbc) {
        this.repository = repository;
        this.jdbc = jdbc;
    }

    @Override
    public Notification save(Notification notification) {
        var entity = NotificationPersistenceMapper.toEntity(notification);
        return NotificationPersistenceMapper.toDomain(repository.save(entity));
    }

    // Una sola sentencia busca y aparta: SKIP LOCKED salta la fila que otra instancia está apartando en ese instante
    // Si quien la apartó cae antes de guardar el resultado, el aviso vuelve a estar disponible en claimedUntil
    @Override
    public Optional<Notification> claimNextDue(Instant now, Instant claimedUntil) {
        return jdbc.sql("""
                UPDATE notifications.notifications
                   SET next_attempt_at = :claimedUntil
                 WHERE id = (SELECT id FROM notifications.notifications
                              WHERE status = 'PENDIENTE' AND next_attempt_at <= :now
                              ORDER BY next_attempt_at, id LIMIT 1
                                FOR UPDATE SKIP LOCKED)
                RETURNING id, account_id, recipient, subject, body, kind, reference_id, status, attempts,
                          failure_reason, created_at, last_attempt_at, next_attempt_at, trace_id
                """)
                .param("now", OffsetDateTime.ofInstant(now, ZoneOffset.UTC))
                .param("claimedUntil", OffsetDateTime.ofInstant(claimedUntil, ZoneOffset.UTC))
                .query(Notification.class).optional();
    }
}
