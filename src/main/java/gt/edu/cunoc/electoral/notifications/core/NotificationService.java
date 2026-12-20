package gt.edu.cunoc.electoral.notifications.core;

import gt.edu.cunoc.electoral.identity.core.moduleapi.AccountContact;
import gt.edu.cunoc.electoral.identity.core.moduleapi.IAccountLookup;
import gt.edu.cunoc.electoral.notifications.core.port.out.IEmailSender;
import gt.edu.cunoc.electoral.notifications.core.port.out.INotificationRepository;
import gt.edu.cunoc.electoral.notifications.domain.Notification;
import gt.edu.cunoc.electoral.notifications.domain.NotificationKind;
import java.time.Clock;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

// Suspende los recursos del trámite confirmado durante la llamada SMTP
@Service
@Slf4j
public class NotificationService {
    private final IAccountLookup accounts;
    private final INotificationRepository notifications;
    private final IEmailSender sender;
    private final Clock clock;

    public NotificationService(IAccountLookup accounts, INotificationRepository notifications,
            IEmailSender sender, Clock clock) {
        this.accounts = accounts;
        this.notifications = notifications;
        this.sender = sender;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void notifyAccount(Long accountId, NotificationKind kind, Long referenceId, String subject, String body) {
        String recipient = accounts.contactOf(accountId).map(AccountContact::email).filter(s -> !s.isBlank()).orElse(null);
        var pending = Notification.pending(recipient, subject, kind, referenceId, clock.instant());
        if (recipient == null) {
            notifications.save(pending.markFailed("Cuenta sin correo de contacto", clock.instant()));
            return;
        }
        var saved = notifications.save(pending);
        try {
            sender.send(recipient, subject, body);
        } catch (RuntimeException failure) {
            log.warn("Falló la entrega de la notificación {} ({})", saved.id(), failure.getClass().getSimpleName());
            notifications.save(saved.markFailed("No se pudo entregar el correo", clock.instant()));
            return;
        }
        notifications.save(saved.markSent(clock.instant()));
    }
}
