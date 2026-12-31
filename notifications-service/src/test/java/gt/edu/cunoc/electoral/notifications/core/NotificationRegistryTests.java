package gt.edu.cunoc.electoral.notifications.core;

import gt.edu.cunoc.electoral.notifications.core.event.CitizenEnrolled;
import gt.edu.cunoc.electoral.notifications.core.event.ReviewResolved;
import gt.edu.cunoc.electoral.notifications.core.event.ReviewResolved.RequestType;
import gt.edu.cunoc.electoral.notifications.core.port.out.INotificationRepository;
import gt.edu.cunoc.electoral.notifications.domain.Notification;
import gt.edu.cunoc.electoral.notifications.domain.NotificationKind;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

// Destinatario y contenido del aviso de cada trámite
class NotificationRegistryTests {
    private final INotificationRepository notifications = mock(INotificationRepository.class);
    private final NotificationRegistry registry = new NotificationRegistry(notifications,
            Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));

    @Test
    void tellsTheRepresentativeWhyTheCandidacyWasObserved() {
        registry.register(new ReviewResolved(RequestType.CANDIDACY, 1L, 2L, "Ana", "ALCALDIA", "OBSERVADO",
                "Aclarar documento"));

        assertThat(registered()).isEqualTo(Notification.pending(2L, NotificationKind.CANDIDACY_REVIEW, 1L,
                "Revisión de candidatura",
                "Candidatura: Ana (ALCALDIA)\nEstado: OBSERVADO\nMotivo: Aclarar documento", null, Instant.EPOCH));
    }

    @Test
    void omitsTheReasonWhenThePartyIsApproved() {
        registry.register(new ReviewResolved(RequestType.PARTY, 4L, 2L, "Horizonte", null, "APROBADO", null));

        assertThat(registered()).isEqualTo(Notification.pending(2L, NotificationKind.PARTY_REVIEW, 4L,
                "Revisión de partido", "Partido: Horizonte\nEstado: APROBADO", null, Instant.EPOCH));
    }

    @Test
    void tellsTheCitizenOnlyWhereToVote() {
        registry.register(new CitizenEnrolled(1L, 3L, "Escuela", "Zona 1", "M-01"));

        assertThat(registered()).isEqualTo(Notification.pending(3L, NotificationKind.ENROLLMENT, 1L,
                "Confirmación de empadronamiento",
                "Su empadronamiento quedó confirmado.\nCentro: Escuela\nDirección: Zona 1\nMesa: M-01\n",
                null, Instant.EPOCH));
    }

    private Notification registered() {
        var saved = ArgumentCaptor.forClass(Notification.class);
        verify(notifications).save(saved.capture());
        return saved.getValue();
    }
}
