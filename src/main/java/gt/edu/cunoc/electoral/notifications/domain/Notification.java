package gt.edu.cunoc.electoral.notifications.domain;

import java.time.Instant;

// Registro del único intento de entrega, sin el contenido del mensaje
public record Notification(Long id, String recipient, String subject, NotificationKind kind, Long referenceId,
        NotificationStatus status, int attempts, String failureReason, Instant createdAt, Instant lastAttemptAt) {

    public static Notification pending(String recipient, String subject, NotificationKind kind, Long referenceId,
            Instant now) {
        return new Notification(null, recipient, subject, kind, referenceId, NotificationStatus.PENDIENTE,
                0, null, now, null);
    }

    public Notification markSent(Instant now) {
        return finish(NotificationStatus.ENVIADA, null, now);
    }

    public Notification markFailed(String reason, Instant now) {
        return finish(NotificationStatus.FALLIDA, reason, now);
    }

    private Notification finish(NotificationStatus result, String reason, Instant now) {
        if (status != NotificationStatus.PENDIENTE) {
            throw new IllegalStateException("La notificación ya fue procesada");
        }
        return new Notification(id, recipient, subject, kind, referenceId, result, 1, reason, createdAt, now);
    }
}
