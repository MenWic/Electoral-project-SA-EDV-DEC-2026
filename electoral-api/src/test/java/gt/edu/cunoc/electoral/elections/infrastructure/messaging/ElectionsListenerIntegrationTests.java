package gt.edu.cunoc.electoral.elections.infrastructure.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import gt.edu.cunoc.electoral.ElectionFixtures;
import gt.edu.cunoc.electoral.TestcontainersConfiguration;
import gt.edu.cunoc.electoral.shared.messaging.EventTopology;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

// El mensaje se escribe a mano: es el contrato JSON con voting-service, no una clase compartida
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class ElectionsListenerIntegrationTests {
    @Autowired
    private RabbitTemplate rabbit;

    @Autowired
    private JdbcClient jdbc;

    @BeforeEach
    void emptyElections() {
        jdbc.sql("TRUNCATE elections.elections CASCADE").update();
    }

    @Test
    void publishesTheElectionOnceItsFinalResultsArePublic(CapturedOutput output) {
        Long electionId = new ElectionFixtures(jdbc).electionReadyToSchedule("GT-2027");
        jdbc.sql("UPDATE elections.elections SET status = 'CERRADA'").update();
        UUID event = UUID.randomUUID();

        send(event, electionId);
        send(event, electionId);

        await().until(() -> output.getAll().contains(
                "Evento repetido, se descarta: ResultadosDefinitivosPublicados " + event));
        assertThat(jdbc.sql("SELECT status FROM elections.elections").query(String.class).single())
                .isEqualTo("PUBLICADA");
    }

    private void send(UUID event, Long electionId) {
        String envelope = """
                {"eventId":"%s","type":"ResultadosDefinitivosPublicados","version":1,
                "occurredAt":"2027-06-21T06:00:00Z","data":{"electionId":%d}}
                """.formatted(event, electionId);
        rabbit.send(EventTopology.EXCHANGE, "ResultadosDefinitivosPublicados",
                MessageBuilder.withBody(envelope.getBytes(StandardCharsets.UTF_8))
                        .setContentType(MessageProperties.CONTENT_TYPE_JSON).build());
    }
}
