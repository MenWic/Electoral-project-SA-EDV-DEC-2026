package gt.edu.cunoc.electoral.notifications.core;

import gt.edu.cunoc.electoral.identity.core.moduleapi.AccountContact;
import gt.edu.cunoc.electoral.identity.core.moduleapi.IAccountLookup;
import gt.edu.cunoc.electoral.notifications.core.port.out.IEmailSender;
import gt.edu.cunoc.electoral.notifications.core.port.out.INotificationRepository;
import gt.edu.cunoc.electoral.notifications.domain.Notification;
import gt.edu.cunoc.electoral.notifications.domain.NotificationKind;
import java.time.Clock;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

// Envía un correo al titular de una cuenta y deja su registro: ENVIADA o FALLIDA, sin revertir el trámite
// NOT_SUPPORTED: cada guardado confirma por su cuenta y ninguna conexión queda abierta durante la llamada SMTP
@Component
@Slf4j
public class EmailNotifier {
    private final IAccountLookup accounts;
    private final INotificationRepository notifications;
    private final IEmailSender sender;
    private final Clock clock;

    public EmailNotifier(IAccountLookup accounts, INotificationRepository notifications, IEmailSender sender,
            Clock clock) {
        this.accounts = accounts;
        this.notifications = notifications;
        this.sender = sender;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void send(Long accountId, NotificationKind kind, Long referenceId, String subject, String body) {
        Optional<String> recipient = accounts.contactOf(accountId)
                .map(AccountContact::email)
                .filter(email -> !email.isBlank());
        if (recipient.isEmpty()) {
            notifications.save(Notification.pending(null, subject, kind, referenceId, clock.instant())
                    .markFailed("Cuenta sin correo de contacto", clock.instant()));
            return;
        }
        Notification pending = notifications.save(
                Notification.pending(recipient.get(), subject, kind, referenceId, clock.instant()));
        try {
            sender.send(recipient.get(), subject, body);
        } catch (RuntimeException failure) {
            log.warn("Falló la entrega de la notificación {} ({})", pending.id(), failure.getClass().getSimpleName());
            notifications.save(pending.markFailed("No se pudo entregar el correo", clock.instant()));
            return;
        }
        notifications.save(pending.markSent(clock.instant()));
    }
}
