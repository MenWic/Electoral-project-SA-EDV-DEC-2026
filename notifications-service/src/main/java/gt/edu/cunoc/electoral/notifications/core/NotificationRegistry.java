package gt.edu.cunoc.electoral.notifications.core;

import gt.edu.cunoc.electoral.notifications.core.event.CitizenEnrolled;
import gt.edu.cunoc.electoral.notifications.core.event.ReviewResolved;
import gt.edu.cunoc.electoral.notifications.core.port.out.INotificationRepository;
import gt.edu.cunoc.electoral.notifications.domain.Notification;
import gt.edu.cunoc.electoral.notifications.domain.NotificationKind;
import java.time.Clock;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

// Redacta el aviso de cada trámite y lo deja PENDIENTE; NotificationDelivery lo envía después
@Component
public class NotificationRegistry {
    private final INotificationRepository notifications;
    private final Clock clock;

    public NotificationRegistry(INotificationRepository notifications, Clock clock) {
        this.notifications = notifications;
        this.clock = clock;
    }

    public void register(ReviewResolved review) {
        switch (review.requestType()) {
            case PARTY -> save(review.representativeAccountId(), NotificationKind.PARTY_REVIEW, review.requestId(),
                    "Revisión de partido", decision("Partido: " + review.subjectName(), review));
            case CANDIDACY -> save(review.representativeAccountId(), NotificationKind.CANDIDACY_REVIEW,
                    review.requestId(), "Revisión de candidatura",
                    decision("Candidatura: " + review.subjectName() + " (" + review.position() + ")", review));
        }
    }

    public void register(CitizenEnrolled enrollment) {
        String body = """
                Su empadronamiento quedó confirmado.
                Centro: %s
                Dirección: %s
                Mesa: %s
                """.formatted(enrollment.centerName(), enrollment.centerAddress(), enrollment.tableCode());
        save(enrollment.citizenAccountId(), NotificationKind.ENROLLMENT, enrollment.electionId(),
                "Confirmación de empadronamiento", body);
    }

    private void save(Long accountId, NotificationKind kind, Long referenceId, String subject, String body) {
        notifications.save(Notification.pending(accountId, kind, referenceId, subject, body, MDC.get("traceId"),
                clock.instant()));
    }

    private static String decision(String request, ReviewResolved review) {
        String message = request + "\nEstado: " + review.newStatus();
        if (review.reason() == null || review.reason().isBlank()) {
            return message;
        }
        return message + "\nMotivo: " + review.reason();
    }
}
