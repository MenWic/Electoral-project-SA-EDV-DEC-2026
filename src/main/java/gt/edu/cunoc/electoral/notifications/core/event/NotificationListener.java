package gt.edu.cunoc.electoral.notifications.core.event;

import gt.edu.cunoc.electoral.notifications.core.NotificationService;
import gt.edu.cunoc.electoral.notifications.domain.NotificationKind;
import gt.edu.cunoc.electoral.padron.core.moduleapi.CitizenEnrolled;
import gt.edu.cunoc.electoral.partidos.core.moduleapi.CandidacyReviewed;
import gt.edu.cunoc.electoral.partidos.core.moduleapi.PartyReviewed;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

// Solo se notifica al titular después de confirmar el trámite
@Component
class NotificationListener {
    private final NotificationService notifications;

    NotificationListener(NotificationService notifications) {
        this.notifications = notifications;
    }

    @TransactionalEventListener
    void on(PartyReviewed event) {
        notifications.notifyAccount(event.representativeAccountId(), NotificationKind.PARTY_REVIEW,
                event.partyId(), "Revisión de partido", decision("Partido: " + event.partyName(),
                        event.newStatus(), event.reason()));
    }

    @TransactionalEventListener
    void on(CandidacyReviewed event) {
        String candidate = "Candidatura: " + event.candidateNames() + " (" + event.position() + ")";
        notifications.notifyAccount(event.representativeAccountId(), NotificationKind.CANDIDACY_REVIEW,
                event.candidacyId(), "Revisión de candidatura", decision(candidate, event.newStatus(), event.reason()));
    }

    private String decision(String request, String status, String reason) {
        String message = request + "\nEstado: " + status;
        return reason == null || reason.isBlank() ? message : message + "\nMotivo: " + reason;
    }

    @TransactionalEventListener
    void on(CitizenEnrolled event) {
        String body = """
                Su empadronamiento quedó confirmado.
                Centro: %s
                Dirección: %s
                Mesa: %s
                """.formatted(event.centerName(), event.centerAddress(), event.tableCode());
        notifications.notifyAccount(event.citizenAccountId(), NotificationKind.ENROLLMENT, event.electionId(),
                "Confirmación de empadronamiento", body);
    }
}
