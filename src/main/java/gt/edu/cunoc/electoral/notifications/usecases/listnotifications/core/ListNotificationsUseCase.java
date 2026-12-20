package gt.edu.cunoc.electoral.notifications.usecases.listnotifications.core;

import gt.edu.cunoc.electoral.notifications.usecases.listnotifications.core.port.out.INotificationReader;
import gt.edu.cunoc.electoral.shared.errors.InvalidInputException;
import java.util.List;
import org.springframework.stereotype.Service;

// Restringe el orden al campo de creación
@Service
public class ListNotificationsUseCase {
    private final INotificationReader reader;

    public ListNotificationsUseCase(INotificationReader reader) {
        this.reader = reader;
    }

    public List<NotificationResult> execute(ListNotificationsQuery query) {
        boolean ascending = switch (query.sort()) {
            case "createdAt", "createdAt,asc" -> true;
            case "createdAt,desc" -> false;
            default -> throw new InvalidInputException("Orden permitido: createdAt,asc o createdAt,desc");
        };
        return reader.list(query, ascending);
    }
}
