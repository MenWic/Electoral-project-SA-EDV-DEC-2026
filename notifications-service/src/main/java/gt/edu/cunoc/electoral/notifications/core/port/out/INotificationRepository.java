package gt.edu.cunoc.electoral.notifications.core.port.out;

import gt.edu.cunoc.electoral.notifications.domain.Notification;
import java.time.Instant;
import java.util.List;

// Registro de notificaciones y de las que ya toca enviar
public interface INotificationRepository {
    Notification save(Notification notification);

    List<Notification> findDue(Instant now);
}
