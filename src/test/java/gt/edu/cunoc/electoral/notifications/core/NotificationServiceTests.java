package gt.edu.cunoc.electoral.notifications.core;

import gt.edu.cunoc.electoral.identity.core.moduleapi.AccountContact;
import gt.edu.cunoc.electoral.identity.core.moduleapi.IAccountLookup;
import gt.edu.cunoc.electoral.notifications.core.port.out.IEmailSender;
import gt.edu.cunoc.electoral.notifications.domain.Notification;
import gt.edu.cunoc.electoral.notifications.domain.NotificationKind;
import gt.edu.cunoc.electoral.notifications.domain.NotificationStatus;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.ArgumentMatchers.anyString;

// Comprueba las escrituras sin un servidor de correo
class NotificationServiceTests {
    private final IEmailSender sender = mock(IEmailSender.class);
    private final IAccountLookup accounts = mock(IAccountLookup.class);
    private final List<Notification> saved = new java.util.ArrayList<>();
    private final NotificationService service = new NotificationService(accounts, notification -> {
        saved.add(notification);
        return notification;
    }, sender, Clock.systemUTC());

    private void send() {
        service.notifyAccount(7L, NotificationKind.PARTY_REVIEW, 1L, "Asunto", "Mensaje");
    }

    @Test
    void delivers() {
        when(accounts.contactOf(7L)).thenReturn(Optional.of(new AccountContact(7L, "demo@example.org")));
        send();
        verify(sender).send("demo@example.org", "Asunto", "Mensaje");
        assertThat(saved).extracting(Notification::status)
                .containsExactly(NotificationStatus.PENDIENTE, NotificationStatus.ENVIADA);
    }

    @Test
    void containsDeliveryFailure() {
        when(accounts.contactOf(7L)).thenReturn(Optional.of(new AccountContact(7L, "demo@example.org")));
        doThrow(new IllegalStateException("SMTP")).when(sender).send(anyString(), anyString(), anyString());
        send();
        assertThat(saved.getLast().status()).isEqualTo(NotificationStatus.FALLIDA);
    }

    @Test
    void skipsMissingContact() {
        send();
        verifyNoInteractions(sender);
        assertThat(saved.getLast().status()).isEqualTo(NotificationStatus.FALLIDA);
    }
}
