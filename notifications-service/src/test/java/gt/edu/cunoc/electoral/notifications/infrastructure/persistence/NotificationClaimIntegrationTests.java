package gt.edu.cunoc.electoral.notifications.infrastructure.persistence;

import gt.edu.cunoc.electoral.TestcontainersConfiguration;
import gt.edu.cunoc.electoral.notifications.core.port.out.INotificationRepository;
import gt.edu.cunoc.electoral.notifications.domain.Notification;
import gt.edu.cunoc.electoral.notifications.domain.NotificationKind;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import static org.assertj.core.api.Assertions.assertThat;

// Varias instancias del servicio buscan avisos en la misma tabla: cada uno lo envía una sola
@SpringBootTest(properties = "electoral.delivery.interval=1h")
@Import(TestcontainersConfiguration.class)
class NotificationClaimIntegrationTests {
    private static final int NOTIFICATIONS = 40;
    private static final int INSTANCES = 4;
    private static final Instant NOW = Instant.parse("2026-12-30T12:00:00Z");
    private static final Duration CLAIM = Duration.ofSeconds(30);

    @Autowired
    private INotificationRepository notifications;

    @Autowired
    private JdbcClient jdbc;

    @BeforeEach
    void clear() {
        jdbc.sql("TRUNCATE notifications.notifications").update();
    }

    @Test
    void eachNotificationIsClaimedByOnlyOneInstance() throws Exception {
        for (long account = 1; account <= NOTIFICATIONS; account++) {
            savePending(account);
        }

        List<Long> claimed = new ArrayList<>();
        try (var instances = Executors.newFixedThreadPool(INSTANCES)) {
            Callable<List<Long>> instance = this::claimAll;
            for (var result : instances.invokeAll(List.of(instance, instance, instance, instance))) {
                claimed.addAll(result.get());
            }
        }

        assertThat(claimed).hasSize(NOTIFICATIONS).doesNotHaveDuplicates();
    }

    @Test
    void aNotificationReturnsWhenWhoClaimedItNeverFinished() {
        savePending(1L);
        assertThat(notifications.claimNextDue(NOW, NOW.plus(CLAIM))).isPresent();

        assertThat(notifications.claimNextDue(NOW.plusSeconds(29), NOW.plusSeconds(59))).isEmpty();
        assertThat(notifications.claimNextDue(NOW.plus(CLAIM), NOW.plusSeconds(60))).isPresent();
    }

    private List<Long> claimAll() {
        List<Long> claimed = new ArrayList<>();
        Optional<Notification> next = notifications.claimNextDue(NOW, NOW.plus(CLAIM));
        while (next.isPresent()) {
            claimed.add(next.get().id());
            next = notifications.claimNextDue(NOW, NOW.plus(CLAIM));
        }
        return claimed;
    }

    private void savePending(Long accountId) {
        notifications.save(Notification.pending(accountId, NotificationKind.ENROLLMENT, 1L, "Asunto", "Mensaje",
                "traza-de-prueba", NOW));
    }
}
