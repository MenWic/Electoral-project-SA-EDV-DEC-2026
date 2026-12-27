package gt.edu.cunoc.electoral.notifications.domain;

import java.time.Instant;

// Aviso a una cuenta y sus intentos de entrega. El cuerpo solo existe mientras está PENDIENTE: después ya no hace falta
// traceId es la petición que originó el aviso: permite seguirla hasta su correo
public record Notification(Long id, Long accountId, String recipient, String subject, String body,
        NotificationKind kind, Long referenceId, NotificationStatus status, int attempts, String failureReason,
        Instant createdAt, Instant lastAttemptAt, Instant nextAttemptAt, String traceId) {

    public static Notification pending(Long accountId, NotificationKind kind, Long referenceId, String subject,
            String body, String traceId, Instant now) {
        return new Notification(null, accountId, null, subject, body, kind, referenceId, NotificationStatus.PENDIENTE,
                0, null, now, null, now, traceId);
    }

    public Notification markSent(String address, Instant now) {
        requirePending();
        return new Notification(id, accountId, address, subject, null, kind, referenceId, NotificationStatus.ENVIADA,
                attempts + 1, null, createdAt, now, null, traceId);
    }

    // Vuelve a intentarse más tarde o, agotados los intentos, queda FALLIDA
    public Notification markFailedAttempt(String address, String reason, RetryPolicy policy, Instant now) {
        requirePending();
        int attempted = attempts + 1;
        if (policy.allowsAnotherAfter(attempted)) {
            return new Notification(id, accountId, address, subject, body, kind, referenceId,
                    NotificationStatus.PENDIENTE, attempted, reason, createdAt, now,
                    now.plus(policy.delayAfter(attempted)), traceId);
        }
        return new Notification(id, accountId, address, subject, null, kind, referenceId, NotificationStatus.FALLIDA,
                attempted, reason, createdAt, now, null, traceId);
    }

    private void requirePending() {
        if (status != NotificationStatus.PENDIENTE) {
            throw new IllegalStateException("La notificación ya fue procesada");
        }
    }
}
