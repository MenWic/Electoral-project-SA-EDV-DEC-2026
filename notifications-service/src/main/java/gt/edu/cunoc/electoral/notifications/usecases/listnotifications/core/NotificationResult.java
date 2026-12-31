package gt.edu.cunoc.electoral.notifications.usecases.listnotifications.core;

import gt.edu.cunoc.electoral.notifications.domain.NotificationKind;
import gt.edu.cunoc.electoral.notifications.domain.NotificationStatus;
import java.time.Instant;

// Proyección de auditoría sin contenido del correo
public record NotificationResult(Long id, String recipient, String subject, NotificationKind kind,
        Long referenceId, NotificationStatus status, int attempts, String failureReason, Instant createdAt,
        Instant lastAttemptAt, Instant nextAttemptAt) { }
