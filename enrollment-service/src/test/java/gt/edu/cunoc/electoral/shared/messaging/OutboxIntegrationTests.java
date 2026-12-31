package gt.edu.cunoc.electoral.shared.messaging;

import static gt.edu.cunoc.electoral.padron.EnrollmentFixtures.ELECTION;
import static gt.edu.cunoc.electoral.padron.EnrollmentFixtures.cui;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import gt.edu.cunoc.electoral.TestTokens;
import gt.edu.cunoc.electoral.TestcontainersConfiguration;
import gt.edu.cunoc.electoral.padron.EnrollmentFixtures;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.rabbitmq.RabbitMQContainer;

// Un RabbitMQ caído no impide empadronarse: retrasa el evento sin perderlo
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class OutboxIntegrationTests {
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
    private CircuitBreakerRegistry circuits;

    @Test
    void enrollsWithRabbitDownAndSendsTheEventWhenItReturns() throws Exception {
        EnrollmentFixtures.givenProgrammedElection(jdbc, circuits, 10);
        await().until(() -> pendingEvents() == 0);
        broker.purgeQueue(EventTopology.VOTING_QUEUE);

        container.execInContainer("rabbitmqctl", "stop_app");
        try {
            mvc.perform(post("/api/v1/elections/" + ELECTION + "/enrollments")
                    .with(TestTokens.citizen(71, cui(71))).header("X-Trace-Id", "traza-del-padron"))
                    .andExpect(status().isCreated());
            assertThat(pendingEvents()).isEqualTo(1);
        } finally {
            container.execInContainer("rabbitmqctl", "start_app");
        }

        var message = await().until(() -> rabbit.receive(EventTopology.VOTING_QUEUE, 1_000), found -> found != null);
        assertThat(new String(message.getBody(), StandardCharsets.UTF_8))
                .contains("EmpadronamientoConfirmado", "\"citizenAccountId\":71").doesNotContain(cui(71));
        assertThat(message.getMessageProperties().getHeaders()).containsEntry("X-Trace-Id", "traza-del-padron");
    }

    private long pendingEvents() {
        return jdbc.sql("SELECT COUNT(*) FROM messaging.outbox_events WHERE published_at IS NULL")
                .query(Long.class).single();
    }
}
