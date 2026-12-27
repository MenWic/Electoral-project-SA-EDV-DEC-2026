package gt.edu.cunoc.electoral.shared.messaging;

import gt.edu.cunoc.electoral.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.rabbitmq.RabbitMQContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// El evento sale solo si el cambio se confirmó, y un RabbitMQ caído lo retrasa sin perderlo
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class OutboxIntegrationTests {
    private record AccountTested(int number) implements OutgoingEvent {
        @Override
        public String type() {
            return "CuentaRegistrada";
        }
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private RabbitTemplate rabbit;

    @Autowired
    private AmqpAdmin broker;

    @Autowired
    private RabbitMQContainer container;

    @Autowired
    private ApplicationEventPublisher events;

    @Autowired
    private TransactionTemplate transactions;

    @Autowired
    private ObjectMapper json;

    @BeforeEach
    void startWithoutEvents() {
        await().until(() -> pendingEvents() == 0);
        broker.purgeQueue(EventTopology.NOTIFICATIONS_QUEUE);
    }

    @Test
    void confirmsTheOperationWithRabbitDownAndSendsTheEventWhenItReturns() throws Exception {
        container.execInContainer("rabbitmqctl", "stop_app");
        try {
            mvc.perform(post("/api/v1/auth/register").header("X-Trace-Id", "traza-del-registro")
                    .contentType(MediaType.APPLICATION_JSON).content("""
                            {"cui":"2884964280101","email":"pendiente@example.org","password":"clave-demo-77"}
                            """)).andExpect(status().isCreated());
            assertThat(pendingEvents()).isEqualTo(1);
        } finally {
            container.execInContainer("rabbitmqctl", "start_app");
        }

        Message message = receive();
        JsonNode envelope = json.readTree(message.getBody());
        assertThat(envelope.path("type").asString()).isEqualTo("CuentaRegistrada");
        assertThat(envelope.path("version").asInt()).isEqualTo(1);
        assertThat(envelope.path("eventId").asString()).isNotBlank();
        assertThat(envelope.path("occurredAt").asString()).isNotBlank();
        assertThat(envelope.path("data").propertyNames()).containsExactlyInAnyOrder("accountId", "email");
        assertThat(message.getMessageProperties().getHeaders()).containsEntry("X-Trace-Id", "traza-del-registro");
        await().until(() -> pendingEvents() == 0);
    }

    @Test
    void sendsTheEventsInTheOrderTheyHappened() {
        transactions.executeWithoutResult(status -> {
            events.publishEvent(new AccountTested(1));
            events.publishEvent(new AccountTested(2));
        });

        assertThat(numberOf(receive())).isEqualTo(1);
        assertThat(numberOf(receive())).isEqualTo(2);
    }

    @Test
    void aRolledBackChangeLeavesNoEvent() {
        long before = savedEvents();

        transactions.executeWithoutResult(status -> {
            events.publishEvent(new AccountTested(3));
            status.setRollbackOnly();
        });

        assertThat(savedEvents()).isEqualTo(before);
    }

    @Test
    void rejectsPublishingOutsideATransaction() {
        assertThatThrownBy(() -> events.publishEvent(new AccountTested(4)))
                .isInstanceOf(IllegalTransactionStateException.class);
    }

    private Message receive() {
        return await().until(() -> rabbit.receive(EventTopology.NOTIFICATIONS_QUEUE, 1_000),
                message -> message != null);
    }

    private int numberOf(Message message) {
        return json.readTree(message.getBody()).path("data").path("number").asInt();
    }

    private long pendingEvents() {
        return jdbc.sql("SELECT COUNT(*) FROM messaging.outbox_events WHERE published_at IS NULL")
                .query(Long.class).single();
    }

    private long savedEvents() {
        return jdbc.sql("SELECT COUNT(*) FROM messaging.outbox_events").query(Long.class).single();
    }
}
