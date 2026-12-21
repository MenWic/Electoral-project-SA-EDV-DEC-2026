package gt.edu.cunoc.electoral.notifications.usecases.listnotifications.core;

import gt.edu.cunoc.electoral.notifications.usecases.listnotifications.core.port.out.INotificationQueryRepository;
import gt.edu.cunoc.electoral.shared.errors.InvalidInputException;
import java.util.List;
import org.springframework.stereotype.Service;

// Caso de uso "listar notificaciones": filtra por estado y tipo; el orden solo admite la fecha de creación
@Service
public class ListNotificationsUseCase {
    private final INotificationQueryRepository queries;

    public ListNotificationsUseCase(INotificationQueryRepository queries) {
        this.queries = queries;
    }

    public List<NotificationResult> execute(ListNotificationsQuery query) {
        boolean ascending = switch (query.sort()) {
            case "createdAt", "createdAt,asc" -> true;
            case "createdAt,desc" -> false;
            default -> throw new InvalidInputException("Orden permitido: createdAt,asc o createdAt,desc");
        };
        return queries.list(query, ascending);
    }
}
