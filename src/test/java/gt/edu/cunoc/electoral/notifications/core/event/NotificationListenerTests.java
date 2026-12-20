package gt.edu.cunoc.electoral.notifications.core.event;

import gt.edu.cunoc.electoral.notifications.core.NotificationService;
import gt.edu.cunoc.electoral.notifications.domain.NotificationKind;
import gt.edu.cunoc.electoral.padron.core.moduleapi.CitizenEnrolled;
import gt.edu.cunoc.electoral.partidos.core.moduleapi.CandidacyReviewed;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

// Contenido de los avisos de candidatura y empadronamiento
class NotificationListenerTests {
    private final NotificationService service = mock(NotificationService.class);
    private final NotificationListener listener = new NotificationListener(service);

    @Test
    void includesReasonForRepresentative() {
        listener.on(new CandidacyReviewed(1L, 2L, "Ana", "ALCALDIA", "OBSERVADO", "Aclarar documento"));
        verify(service).notifyAccount(2L, NotificationKind.CANDIDACY_REVIEW, 1L, "Revisión de candidatura",
                "Candidatura: Ana (ALCALDIA)\nEstado: OBSERVADO\nMotivo: Aclarar documento");
    }

    @Test
    void includesOnlyVotingLocationForCitizen() {
        listener.on(new CitizenEnrolled(1L, 3L, "Escuela", "Zona 1", "M-01", "0101"));
        verify(service).notifyAccount(3L, NotificationKind.ENROLLMENT, 1L, "Confirmación de empadronamiento",
                "Su empadronamiento quedó confirmado.\nCentro: Escuela\nDirección: Zona 1\nMesa: M-01\n");
    }
}
