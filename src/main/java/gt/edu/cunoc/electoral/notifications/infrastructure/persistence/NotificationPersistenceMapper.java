package gt.edu.cunoc.electoral.notifications.infrastructure.persistence;

import gt.edu.cunoc.electoral.notifications.domain.Notification;

// Separa la entidad administrada del registro de dominio
final class NotificationPersistenceMapper {
    private NotificationPersistenceMapper() { }

    static NotificationJpaEntity toEntity(Notification n) {
        return new NotificationJpaEntity(n.id(), n.recipient(), n.subject(), n.kind(), n.referenceId(),
                n.status(), n.attempts(), n.failureReason(), n.createdAt(), n.lastAttemptAt());
    }

    static Notification toDomain(NotificationJpaEntity row) {
        return new Notification(row.getId(), row.getRecipient(), row.getSubject(), row.getKind(), row.getReferenceId(),
                row.getStatus(), row.getAttempts(), row.getFailureReason(), row.getCreatedAt(), row.getLastAttemptAt());
    }
}
