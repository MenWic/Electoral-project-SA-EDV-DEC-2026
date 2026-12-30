package gt.edu.cunoc.electoral.notifications.core;

import gt.edu.cunoc.electoral.configuration.DeliveryProperties;
import gt.edu.cunoc.electoral.notifications.core.port.out.IContactRepository;
import gt.edu.cunoc.electoral.notifications.core.port.out.IEmailSender;
import gt.edu.cunoc.electoral.notifications.core.port.out.INotificationRepository;
import gt.edu.cunoc.electoral.notifications.domain.Notification;
import gt.edu.cunoc.electoral.notifications.domain.NotificationKind;
import gt.edu.cunoc.electoral.notifications.domain.NotificationStatus;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import static org.assertj.core.api.Assertions.assertThat;

// Resultado de cada intento, sin un servidor de correo
class NotificationDeliveryTests {
    private static final Instant NOW = Instant.EPOCH;

    private final FakeNotificationRepository notifications = new FakeNotificationRepository();
    private final FakeContactRepository contacts = new FakeContactRepository();
    private final List<String> sent = new ArrayList<>();

    @Test
    void sendsToTheContactOfTheAccount() {
        contacts.save(7L, "demo@example.org");

        deliverWith((recipient, subject, body) -> sent.add(recipient + "|" + subject + "|" + body));

        assertThat(sent).containsExactly("demo@example.org|Asunto|Mensaje");
        assertThat(notifications.saved.status()).isEqualTo(NotificationStatus.ENVIADA);
    }

    @Test
    void keepsTheNotificationPendingWhenTheProviderFails() {
        contacts.save(7L, "demo@example.org");

        deliverWith((recipient, subject, body) -> {
            throw new IllegalStateException("SMTP");
        });

        assertThat(notifications.saved.status()).isEqualTo(NotificationStatus.PENDIENTE);
        assertThat(notifications.saved.attempts()).isOne();
        assertThat(notifications.saved.failureReason()).isEqualTo("No se pudo entregar el correo");
        assertThat(notifications.saved.nextAttemptAt()).isEqualTo(NOW.plusSeconds(10));
    }

    @Test
    void waitsForTheContactInsteadOfSending() {
        deliverWith((recipient, subject, body) -> sent.add(recipient));

        assertThat(sent).isEmpty();
        assertThat(notifications.saved.status()).isEqualTo(NotificationStatus.PENDIENTE);
        assertThat(notifications.saved.failureReason()).isEqualTo("Cuenta sin correo de contacto");
    }

    @Test
    void deliversUnderTheTraceOfTheRequestThatOriginatedIt() {
        contacts.save(7L, "demo@example.org");

        deliverWith((recipient, subject, body) -> sent.add(MDC.get("traceId")));

        assertThat(sent).containsExactly("traza-del-tramite");
        assertThat(MDC.get("traceId")).isNull();
    }

    private void deliverWith(IEmailSender sender) {
        notifications.save(Notification.pending(7L, NotificationKind.PARTY_REVIEW, 1L, "Asunto", "Mensaje",
                "traza-del-tramite", NOW));
        new NotificationDelivery(notifications, contacts, sender,
                new DeliveryProperties(Duration.ofSeconds(1), Duration.ofSeconds(30), 3, Duration.ofSeconds(10)),
                Clock.fixed(NOW, ZoneOffset.UTC)).deliverPending();
    }

    private static final class FakeNotificationRepository implements INotificationRepository {
        private Notification saved;

        @Override
        public Notification save(Notification notification) {
            saved = notification;
            return notification;
        }

        @Override
        public Optional<Notification> claimNextDue(Instant now, Instant claimedUntil) {
            return Optional.of(saved).filter(pending -> pending.status() == NotificationStatus.PENDIENTE
                    && !pending.nextAttemptAt().isAfter(now));
        }
    }

    private static final class FakeContactRepository implements IContactRepository {
        private final Map<Long, String> emails = new HashMap<>();

        @Override
        public void save(Long accountId, String email) {
            emails.put(accountId, email);
        }

        @Override
        public Optional<String> emailOf(Long accountId) {
            return Optional.ofNullable(emails.get(accountId));
        }
    }
}
