package gt.edu.cunoc.electoral.notifications.core.event;

import gt.edu.cunoc.electoral.notifications.core.EmailNotifier;
import gt.edu.cunoc.electoral.notifications.domain.NotificationKind;
import gt.edu.cunoc.electoral.padron.core.moduleapi.CitizenEnrolled;
import gt.edu.cunoc.electoral.partidos.core.moduleapi.CandidacyReviewed;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

// Contenido de los avisos de candidatura y empadronamiento
class NotificationsListenerTests {
    private final EmailNotifier notifier = mock(EmailNotifier.class);
    private final NotificationsListener listener = new NotificationsListener(notifier);

    @Test
    void includesReasonForRepresentative() {
        listener.on(new CandidacyReviewed(1L, 2L, "Ana", "ALCALDIA", "OBSERVADO", "Aclarar documento"));
        verify(notifier).send(2L, NotificationKind.CANDIDACY_REVIEW, 1L, "Revisión de candidatura",
                "Candidatura: Ana (ALCALDIA)\nEstado: OBSERVADO\nMotivo: Aclarar documento");
    }

    @Test
    void includesOnlyVotingLocationForCitizen() {
        listener.on(new CitizenEnrolled(1L, 3L, "Escuela", "Zona 1", "M-01", "0101"));
        verify(notifier).send(3L, NotificationKind.ENROLLMENT, 1L, "Confirmación de empadronamiento",
                "Su empadronamiento quedó confirmado.\nCentro: Escuela\nDirección: Zona 1\nMesa: M-01\n");
    }
}
