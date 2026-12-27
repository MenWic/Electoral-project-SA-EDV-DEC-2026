package gt.edu.cunoc.electoral.padron.infrastructure.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import gt.edu.cunoc.electoral.TestcontainersConfiguration;
import gt.edu.cunoc.electoral.padron.core.port.out.IElectionCopyRepository;
import gt.edu.cunoc.electoral.shared.messaging.EventTopology;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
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

// El mensaje se escribe a mano: es el contrato JSON entre servicios, no una clase compartida
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class PadronListenerIntegrationTests {
    @Autowired
    private RabbitTemplate rabbit;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private IElectionCopyRepository elections;

    @Test
    void opensEnrollmentForAProgrammedElectionOnceEvenIfTheEventRepeats(CapturedOutput output) {
        jdbc.sql("DELETE FROM padron.election_copies").update();
        UUID event = UUID.randomUUID();

        send(event);
        send(event);

        await().until(() -> output.getAll().contains("Evento repetido, se descarta: EleccionProgramada " + event));
        assertThat(elections.findByCode("GT-2028")).hasValueSatisfying(election -> {
            assertThat(election.electionId()).isEqualTo(28L);
            assertThat(election.enrollmentDeadline()).isEqualTo(Instant.parse("2028-05-01T06:00:00Z"));
            assertThat(election.startsAt()).isEqualTo(Instant.parse("2028-06-18T13:00:00Z"));
        });
    }

    private void send(UUID event) {
        String envelope = """
                {"eventId":"%s","type":"EleccionProgramada","version":1,"occurredAt":"2028-04-01T06:00:00Z",
                "data":{"electionId":28,"code":"GT-2028","enrollmentDeadline":"2028-05-01T06:00:00Z",
                "startsAt":"2028-06-18T13:00:00Z","unCampoNuevo":true}}
                """.formatted(event);
        rabbit.send(EventTopology.EXCHANGE, "EleccionProgramada",
                MessageBuilder.withBody(envelope.getBytes(StandardCharsets.UTF_8))
                        .setContentType(MessageProperties.CONTENT_TYPE_JSON).build());
    }
}
