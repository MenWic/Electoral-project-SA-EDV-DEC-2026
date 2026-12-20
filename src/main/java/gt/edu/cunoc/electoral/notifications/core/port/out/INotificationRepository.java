package gt.edu.cunoc.electoral.notifications.core.port.out;

import gt.edu.cunoc.electoral.notifications.domain.Notification;

// Escritura independiente del trámite que originó el aviso
public interface INotificationRepository {
    Notification save(Notification notification);
}
