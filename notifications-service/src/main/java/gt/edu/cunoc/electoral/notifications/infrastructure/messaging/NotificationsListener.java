package gt.edu.cunoc.electoral.notifications.infrastructure.messaging;

import gt.edu.cunoc.electoral.notifications.core.NotificationRegistry;
import gt.edu.cunoc.electoral.notifications.core.event.AccountRegistered;
import gt.edu.cunoc.electoral.notifications.core.event.CitizenEnrolled;
import gt.edu.cunoc.electoral.notifications.core.event.ReviewResolved;
import gt.edu.cunoc.electoral.notifications.core.port.out.IContactRepository;
import gt.edu.cunoc.electoral.shared.messaging.EventEnvelope;
import gt.edu.cunoc.electoral.shared.messaging.EventTopology;
import gt.edu.cunoc.electoral.shared.messaging.IncomingEvents;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

// Todo lo que notifications escucha de otros servicios. Solo guarda: el correo sale después, fuera de la transacción
@Component
class NotificationsListener {
    private final IncomingEvents incoming;
    private final NotificationRegistry registry;
    private final IContactRepository contacts;
    private final ObjectMapper json;

    NotificationsListener(IncomingEvents incoming, NotificationRegistry registry, IContactRepository contacts,
            ObjectMapper json) {
        this.incoming = incoming;
        this.registry = registry;
        this.contacts = contacts;
        this.json = json;
    }

    @RabbitListener(queues = EventTopology.NOTIFICATIONS_QUEUE)
    void on(@Payload EventEnvelope event, @Header(name = "X-Trace-Id", required = false) String traceId) {
        incoming.handle(event, traceId, () -> dispatch(event));
    }

    private void dispatch(EventEnvelope event) {
        switch (event.type()) {
            case "RevisionResuelta" -> registry.register(json.treeToValue(event.data(), ReviewResolved.class));
            case "EmpadronamientoConfirmado" ->
                    registry.register(json.treeToValue(event.data(), CitizenEnrolled.class));
            case "CuentaRegistrada" -> saveContact(json.treeToValue(event.data(), AccountRegistered.class));
            default -> throw new IllegalArgumentException("Evento sin consumidor: " + event.type());
        }
    }

    private void saveContact(AccountRegistered account) {
        contacts.save(account.accountId(), account.email());
    }
}
