package gt.edu.cunoc.electoral.notifications.domain;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Una entrega finalizada no admite otro resultado
class NotificationTests {
    private final Notification pending = Notification.pending("demo@example.org", "Revisión",
            NotificationKind.PARTY_REVIEW, 3L, Instant.EPOCH);

    @Test
    void marksSent() {
        var sent = pending.markSent(Instant.EPOCH);
        assertThat(sent.status()).isEqualTo(NotificationStatus.ENVIADA);
        assertThat(sent.attempts()).isOne();
        assertThat(sent.lastAttemptAt()).isEqualTo(Instant.EPOCH);
    }

    @Test
    void recordsFailure() {
        var failed = pending.markFailed("Sin contacto", Instant.EPOCH);
        assertThat(failed.status()).isEqualTo(NotificationStatus.FALLIDA);
        assertThat(failed.failureReason()).isEqualTo("Sin contacto");
    }

    @Test
    void preventsSecondAttempt() {
        var sent = pending.markSent(Instant.EPOCH);
        assertThatThrownBy(() -> sent.markSent(Instant.EPOCH)).isInstanceOf(IllegalStateException.class);
    }
}
