package gt.edu.cunoc.electoral.notifications.infrastructure.persistence;

import gt.edu.cunoc.electoral.notifications.domain.Notification;

// Separa la entidad administrada del registro de dominio
final class NotificationPersistenceMapper {
    private NotificationPersistenceMapper() { }

    static NotificationJpaEntity toEntity(Notification n) {
        return new NotificationJpaEntity(n.id(), n.accountId(), n.recipient(), n.subject(), n.body(), n.kind(),
                n.referenceId(), n.status(), n.attempts(), n.failureReason(), n.createdAt(), n.lastAttemptAt(),
                n.nextAttemptAt(), n.traceId());
    }

    static Notification toDomain(NotificationJpaEntity row) {
        return new Notification(row.getId(), row.getAccountId(), row.getRecipient(), row.getSubject(), row.getBody(),
                row.getKind(), row.getReferenceId(), row.getStatus(), row.getAttempts(), row.getFailureReason(),
                row.getCreatedAt(), row.getLastAttemptAt(), row.getNextAttemptAt(), row.getTraceId());
    }
}
