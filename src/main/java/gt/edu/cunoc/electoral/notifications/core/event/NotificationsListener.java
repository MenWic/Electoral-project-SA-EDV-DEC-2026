package gt.edu.cunoc.electoral.notifications.core.event;

import gt.edu.cunoc.electoral.notifications.core.EmailNotifier;
import gt.edu.cunoc.electoral.notifications.domain.NotificationKind;
import gt.edu.cunoc.electoral.padron.core.moduleapi.CitizenEnrolled;
import gt.edu.cunoc.electoral.partidos.core.moduleapi.CandidacyReviewed;
import gt.edu.cunoc.electoral.partidos.core.moduleapi.PartyReviewed;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

// Reacciones de notifications: avisa al titular después del commit de una revisión o un empadronamiento
// @Async libera la conexión del trámite: sin él, los empadronamientos concurrentes agotaban el pool
@Component
class NotificationsListener {
    private final EmailNotifier notifier;

    NotificationsListener(EmailNotifier notifier) {
        this.notifier = notifier;
    }

    @Async
    @TransactionalEventListener
    void on(PartyReviewed event) {
        String body = decision("Partido: " + event.partyName(), event.newStatus(), event.reason());
        notifier.send(event.representativeAccountId(), NotificationKind.PARTY_REVIEW, event.partyId(),
                "Revisión de partido", body);
    }

    @Async
    @TransactionalEventListener
    void on(CandidacyReviewed event) {
        String request = "Candidatura: " + event.candidateNames() + " (" + event.position() + ")";
        notifier.send(event.representativeAccountId(), NotificationKind.CANDIDACY_REVIEW, event.candidacyId(),
                "Revisión de candidatura", decision(request, event.newStatus(), event.reason()));
    }

    @Async
    @TransactionalEventListener
    void on(CitizenEnrolled event) {
        String body = """
                Su empadronamiento quedó confirmado.
                Centro: %s
                Dirección: %s
                Mesa: %s
                """.formatted(event.centerName(), event.centerAddress(), event.tableCode());
        notifier.send(event.citizenAccountId(), NotificationKind.ENROLLMENT, event.electionId(),
                "Confirmación de empadronamiento", body);
    }

    private static String decision(String request, String status, String reason) {
        String message = request + "\nEstado: " + status;
        if (reason == null || reason.isBlank()) {
            return message;
        }
        return message + "\nMotivo: " + reason;
    }
}
