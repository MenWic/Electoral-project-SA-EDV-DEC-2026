package gt.edu.cunoc.electoral.shared.messaging;

import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Exchange y colas de todo el sistema. Esta clase es igual en cada servicio y todos la declaran completa al conectarse:
// RabbitMQ confirma un mensaje aunque ninguna cola lo reciba, y el Outbox daría por enviado un evento perdido
@Configuration(proxyBeanMethods = false)
public class EventTopology {
    public static final String EXCHANGE = "electoral.events";
    public static final String ELECTORAL_QUEUE = "electoral-api.events";
    public static final String NOTIFICATIONS_QUEUE = "notifications-service.events";
    public static final String ENROLLMENT_QUEUE = "enrollment-service.events";
    public static final String VOTING_QUEUE = "voting-service.events";
    public static final String FAILED_QUEUE = "electoral.events.failed";

    @Bean
    Declarables topology() {
        var exchange = new TopicExchange(EXCHANGE);
        var electoral = queue(ELECTORAL_QUEUE);
        var notifications = queue(NOTIFICATIONS_QUEUE);
        var enrollment = queue(ENROLLMENT_QUEUE);
        var voting = queue(VOTING_QUEUE);
        return new Declarables(exchange, electoral, notifications, enrollment, voting,
                QueueBuilder.durable(FAILED_QUEUE).build(),
                BindingBuilder.bind(electoral).to(exchange).with("ResultadosDefinitivosPublicados"),
                BindingBuilder.bind(notifications).to(exchange).with("RevisionResuelta"),
                BindingBuilder.bind(notifications).to(exchange).with("CuentaRegistrada"),
                BindingBuilder.bind(notifications).to(exchange).with("EmpadronamientoConfirmado"),
                BindingBuilder.bind(enrollment).to(exchange).with("EleccionProgramada"),
                BindingBuilder.bind(voting).to(exchange).with("EleccionProgramada"),
                BindingBuilder.bind(voting).to(exchange).with("EleccionAbierta"),
                BindingBuilder.bind(voting).to(exchange).with("EleccionCerrada"),
                BindingBuilder.bind(voting).to(exchange).with("EmpadronamientoConfirmado"));
    }

    // Lo que falla después de los reintentos pasa a la cola de fallidos por el exchange por defecto
    private static Queue queue(String name) {
        return QueueBuilder.durable(name).deadLetterExchange("").deadLetterRoutingKey(FAILED_QUEUE).build();
    }
}
