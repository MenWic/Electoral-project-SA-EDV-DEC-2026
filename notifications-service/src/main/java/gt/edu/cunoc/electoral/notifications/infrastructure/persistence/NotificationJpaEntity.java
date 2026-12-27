package gt.edu.cunoc.electoral.notifications.infrastructure.persistence;

import gt.edu.cunoc.electoral.notifications.domain.NotificationKind;
import gt.edu.cunoc.electoral.notifications.domain.NotificationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;

// Fila del registro de notificaciones
@Entity
@Table(name = "notifications", schema = "notifications")
@Getter
class NotificationJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Column(length = 254)
    private String recipient;

    @Column(nullable = false, length = 160)
    private String subject;

    // Presente solo mientras el envío está pendiente
    private String body;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private NotificationKind kind;

    @Column(name = "reference_id", nullable = false)
    private Long referenceId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private NotificationStatus status;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "failure_reason", length = 160)
    private String failureReason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "last_attempt_at")
    private Instant lastAttemptAt;

    @Column(name = "next_attempt_at")
    private Instant nextAttemptAt;

    @Column(name = "trace_id", length = 64)
    private String traceId;

    protected NotificationJpaEntity() { }

    NotificationJpaEntity(Long id, Long accountId, String recipient, String subject, String body,
            NotificationKind kind, Long referenceId, NotificationStatus status, int attempts, String failureReason,
            Instant createdAt, Instant lastAttemptAt, Instant nextAttemptAt, String traceId) {
        this.id = id;
        this.accountId = accountId;
        this.recipient = recipient;
        this.subject = subject;
        this.body = body;
        this.kind = kind;
        this.referenceId = referenceId;
        this.status = status;
        this.attempts = attempts;
        this.failureReason = failureReason;
        this.createdAt = createdAt;
        this.lastAttemptAt = lastAttemptAt;
        this.nextAttemptAt = nextAttemptAt;
        this.traceId = traceId;
    }
}
