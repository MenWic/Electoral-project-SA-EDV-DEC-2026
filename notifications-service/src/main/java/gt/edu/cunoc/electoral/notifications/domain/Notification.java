package gt.edu.cunoc.electoral.notifications.domain;

import java.time.Instant;

// Aviso a una cuenta y sus intentos de entrega. El cuerpo solo existe mientras está PENDIENTE: después ya no hace falta
public record Notification(Long id, Long accountId, String recipient, String subject, String body,
        NotificationKind kind, Long referenceId, NotificationStatus status, int attempts, String failureReason,
        Instant createdAt, Instant lastAttemptAt, Instant nextAttemptAt) {

    public static Notification pending(Long accountId, NotificationKind kind, Long referenceId, String subject,
            String body, Instant now) {
        return new Notification(null, accountId, null, subject, body, kind, referenceId, NotificationStatus.PENDIENTE,
                0, null, now, null, now);
    }

    public Notification markSent(String address, Instant now) {
        requirePending();
        return new Notification(id, accountId, address, subject, null, kind, referenceId, NotificationStatus.ENVIADA,
                attempts + 1, null, createdAt, now, null);
    }

    // Vuelve a intentarse más tarde o, agotados los intentos, queda FALLIDA
    public Notification markFailedAttempt(String address, String reason, RetryPolicy policy, Instant now) {
        requirePending();
        int attempted = attempts + 1;
        if (policy.allowsAnotherAfter(attempted)) {
            return new Notification(id, accountId, address, subject, body, kind, referenceId,
                    NotificationStatus.PENDIENTE, attempted, reason, createdAt, now,
                    now.plus(policy.delayAfter(attempted)));
        }
        return new Notification(id, accountId, address, subject, null, kind, referenceId, NotificationStatus.FALLIDA,
                attempted, reason, createdAt, now, null);
    }

    private void requirePending() {
        if (status != NotificationStatus.PENDIENTE) {
            throw new IllegalStateException("La notificación ya fue procesada");
        }
    }
}
