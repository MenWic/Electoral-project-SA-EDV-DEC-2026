package gt.edu.cunoc.electoral.voting.infrastructure.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import gt.edu.cunoc.electoral.TestcontainersConfiguration;
import gt.edu.cunoc.electoral.shared.messaging.EventTopology;
import gt.edu.cunoc.electoral.voting.core.port.out.IEnrolledVoterRepository;
import gt.edu.cunoc.electoral.voting.domain.EnrolledVoter;
import java.nio.charset.StandardCharsets;
import java.util.List;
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

// El mensaje se escribe a mano: es el contrato JSON con enrollment-service, no una clase compartida
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class EnrolledVotersListenerIntegrationTests {
    @Autowired
    private RabbitTemplate rabbit;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private IEnrolledVoterRepository voters;

    @Test
    void copiesTheEnrolledCitizenOnceEvenIfTheEventRepeats(CapturedOutput output) {
        UUID event = UUID.randomUUID();

        send(event);
        send(event);

        await().until(() -> output.getAll().contains(
                "Evento repetido, se descarta: EmpadronamientoConfirmado " + event));
        assertThat(voters.findVoter(28L, 61L)).contains(new EnrolledVoter(28L, 61L, 4L, "0101"));
    }

    @Test
    void theCopyHasNoCui() {
        List<String> columns = jdbc.sql("""
                SELECT column_name FROM information_schema.columns
                WHERE table_schema = 'voting' AND table_name = 'enrolled_voters'
                """).query(String.class).list();

        assertThat(columns).containsExactlyInAnyOrder("election_id", "citizen_account_id", "table_id",
                "municipality_code");
    }

    private void send(UUID event) {
        String envelope = """
                {"eventId":"%s","type":"EmpadronamientoConfirmado","version":1,"occurredAt":"2028-04-01T06:00:00Z",
                "data":{"electionId":28,"citizenAccountId":61,"tableId":4,"centerName":"Escuela Central",
                "centerAddress":"Zona 1","tableCode":"M-1","municipalityCode":"0101"}}
                """.formatted(event);
        rabbit.send(EventTopology.EXCHANGE, "EmpadronamientoConfirmado",
                MessageBuilder.withBody(envelope.getBytes(StandardCharsets.UTF_8))
                        .setContentType(MessageProperties.CONTENT_TYPE_JSON).build());
    }
}
