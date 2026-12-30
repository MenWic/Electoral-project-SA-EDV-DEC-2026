package gt.edu.cunoc.electoral.notifications.core;

import gt.edu.cunoc.electoral.configuration.DeliveryProperties;
import gt.edu.cunoc.electoral.notifications.core.port.out.IContactRepository;
import gt.edu.cunoc.electoral.notifications.core.port.out.IEmailSender;
import gt.edu.cunoc.electoral.notifications.core.port.out.INotificationRepository;
import gt.edu.cunoc.electoral.notifications.domain.Notification;
import gt.edu.cunoc.electoral.notifications.domain.RetryPolicy;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// Envía las notificaciones pendientes y anota cada intento, sin transacción abierta durante la llamada SMTP
// Si el proceso cae entre el envío y la marca de ENVIADA, ese correo puede repetirse: SMTP no permite evitarlo
@Component
@Slf4j
public class NotificationDelivery {
    private final INotificationRepository notifications;
    private final IContactRepository contacts;
    private final IEmailSender sender;
    private final RetryPolicy retryPolicy;
    private final Duration claimTime;
    private final Clock clock;

    public NotificationDelivery(INotificationRepository notifications, IContactRepository contacts,
            IEmailSender sender, DeliveryProperties properties, Clock clock) {
        this.notifications = notifications;
        this.contacts = contacts;
        this.sender = sender;
        this.retryPolicy = new RetryPolicy(properties.maxAttempts(), properties.initialDelay());
        this.claimTime = properties.claimTime();
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${electoral.delivery.interval}")
    public void deliverPending() {
        Optional<Notification> next = claimNext();
        while (next.isPresent()) {
            deliver(next.get());
            next = claimNext();
        }
    }

    private Optional<Notification> claimNext() {
        Instant now = clock.instant();
        return notifications.claimNextDue(now, now.plus(claimTime));
    }

    private void deliver(Notification notification) {
        // La tarea no viene de una petición: retoma la traza de la que originó el aviso
        try (var trace = MDC.putCloseable("traceId", notification.traceId())) {
            notifications.save(attempt(notification));
        }
    }

    private Notification attempt(Notification notification) {
        Optional<String> address = contacts.emailOf(notification.accountId());
        if (address.isEmpty()) {
            return failed(notification, null, "Cuenta sin correo de contacto");
        }
        try {
            sender.send(address.get(), notification.subject(), notification.body());
        } catch (RuntimeException failure) {
            log.warn("Falló la entrega de la notificación {} ({})", notification.id(),
                    failure.getClass().getSimpleName());
            return failed(notification, address.get(), "No se pudo entregar el correo");
        }
        log.info("Notificación {} enviada", notification.id());
        return notification.markSent(address.get(), clock.instant());
    }

    private Notification failed(Notification notification, String address, String reason) {
        return notification.markFailedAttempt(address, reason, retryPolicy, clock.instant());
    }
}
