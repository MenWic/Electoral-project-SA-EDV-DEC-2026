package gt.edu.cunoc.electoral.notifications.core.port.out;

import gt.edu.cunoc.electoral.notifications.domain.Notification;
import java.time.Instant;
import java.util.Optional;

// Registro de notificaciones y de la próxima que toca enviar
public interface INotificationRepository {
    Notification save(Notification notification);

    // La aparta hasta claimedUntil para que otra instancia no envíe el mismo correo
    Optional<Notification> claimNextDue(Instant now, Instant claimedUntil);
}
