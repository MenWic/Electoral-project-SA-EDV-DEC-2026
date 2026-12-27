package gt.edu.cunoc.electoral.notifications.usecases.listnotifications.core.port.out;

import gt.edu.cunoc.electoral.notifications.usecases.listnotifications.core.ListNotificationsQuery;
import gt.edu.cunoc.electoral.notifications.usecases.listnotifications.core.NotificationResult;
import java.util.List;

// Consulta paginada del historial
public interface INotificationQueryRepository {
    List<NotificationResult> list(ListNotificationsQuery query, boolean ascending);
}
