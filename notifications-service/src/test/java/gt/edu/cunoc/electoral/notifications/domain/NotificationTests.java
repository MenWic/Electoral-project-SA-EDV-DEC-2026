package gt.edu.cunoc.electoral.notifications.domain;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Los intentos se cuentan, la espera crece y una entrega finalizada no admite otro resultado
class NotificationTests {
    private static final Instant NOW = Instant.EPOCH;
    private static final String ADDRESS = "demo@example.org";

    private final RetryPolicy policy = new RetryPolicy(3, Duration.ofSeconds(10));
    private final Notification pending = Notification.pending(7L, NotificationKind.PARTY_REVIEW, 3L, "Revisión",
            "Mensaje", null, NOW);

    @Test
    void isDueAsSoonAsItIsRegistered() {
        assertThat(pending.status()).isEqualTo(NotificationStatus.PENDIENTE);
        assertThat(pending.attempts()).isZero();
        assertThat(pending.nextAttemptAt()).isEqualTo(NOW);
    }

    @Test
    void keepsNoBodyNorNextAttemptOnceSent() {
        var sent = pending.markSent(ADDRESS, NOW);

        assertThat(sent.status()).isEqualTo(NotificationStatus.ENVIADA);
        assertThat(sent.attempts()).isOne();
        assertThat(sent.recipient()).isEqualTo(ADDRESS);
        assertThat(sent.body()).isNull();
        assertThat(sent.nextAttemptAt()).isNull();
    }

    @Test
    void waitsTwiceAsLongAfterEachFailedAttempt() {
        var first = failedAttempt(pending);
        var second = failedAttempt(first);

        assertThat(first.nextAttemptAt()).isEqualTo(NOW.plusSeconds(10));
        assertThat(second.nextAttemptAt()).isEqualTo(NOW.plusSeconds(20));
        assertThat(second.status()).isEqualTo(NotificationStatus.PENDIENTE);
        assertThat(second.body()).isEqualTo("Mensaje");
    }

    @Test
    void failsWhenTheAttemptsRunOut() {
        var failed = failedAttempt(failedAttempt(failedAttempt(pending)));

        assertThat(failed.status()).isEqualTo(NotificationStatus.FALLIDA);
        assertThat(failed.attempts()).isEqualTo(3);
        assertThat(failed.failureReason()).isEqualTo("Sin respuesta");
        assertThat(failed.nextAttemptAt()).isNull();
        assertThat(failed.body()).isNull();
    }

    @Test
    void doesNotAcceptAnotherResultOnceFinished() {
        var sent = pending.markSent(ADDRESS, NOW);

        assertThatThrownBy(() -> sent.markSent(ADDRESS, NOW)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> failedAttempt(sent)).isInstanceOf(IllegalStateException.class);
    }

    private Notification failedAttempt(Notification notification) {
        return notification.markFailedAttempt(ADDRESS, "Sin respuesta", policy, NOW);
    }
}
