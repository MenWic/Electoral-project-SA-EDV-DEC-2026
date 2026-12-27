package gt.edu.cunoc.electoral.voting.infrastructure.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import gt.edu.cunoc.electoral.TestcontainersConfiguration;
import gt.edu.cunoc.electoral.shared.messaging.EventTopology;
import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;
import gt.edu.cunoc.electoral.voting.core.port.out.IBallotOptionRepository;
import gt.edu.cunoc.electoral.voting.core.port.out.IElectionCopyRepository;
import gt.edu.cunoc.electoral.voting.core.port.out.IEnrolledVoterRepository;
import gt.edu.cunoc.electoral.voting.domain.BallotOption;
import gt.edu.cunoc.electoral.voting.domain.ElectionStatus;
import gt.edu.cunoc.electoral.voting.domain.EnrolledVoter;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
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

// Los mensajes se escriben a mano: son el contrato JSON con electoral-api y enrollment-service, no clases compartidas
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class VotingListenerIntegrationTests {
    @Autowired
    private RabbitTemplate rabbit;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private IElectionCopyRepository elections;

    @Autowired
    private IBallotOptionRepository options;

    @Autowired
    private IEnrolledVoterRepository voters;

    @Test
    void preparesOpensAndClosesTheElectionFromTheNotices() {
        program(28);
        await().until(() -> elections.findByCode("GT-28").isPresent());
        assertThat(elections.findByCode("GT-28")).hasValueSatisfying(election -> {
            assertThat(election.getStatus()).isEqualTo(ElectionStatus.PROGRAMADA);
            assertThat(election.getName()).isEqualTo("Elecciones 28");
            assertThat(election.getClosesAt()).isEqualTo(Instant.parse("2028-06-19T00:00:00Z"));
        });
        assertThat(options.allOf(28L)).extracting(BallotOption::candidateNames)
                .containsExactly("Ana López y Juan Soto", "Luis Pérez");

        send(UUID.randomUUID(), "EleccionAbierta", "{\"electionId\":28}");
        await().until(() -> statusOf(28) == ElectionStatus.ABIERTA);

        send(UUID.randomUUID(), "EleccionCerrada", "{\"electionId\":28}");
        await().until(() -> statusOf(28) == ElectionStatus.CERRADA);
        assertThat(jdbc.sql("SELECT COUNT(*) FROM voting.tally_rows WHERE election_id = 28").query(Long.class)
                .single()).as("Ana, Luis y un blanco por cargo, todos en cero").isEqualTo(4);
    }

    @Test
    void aRepeatedOrLateNoticeDoesNotReopenAClosedElection(CapturedOutput output) {
        UUID opened = UUID.randomUUID();
        program(29);
        send(opened, "EleccionAbierta", "{\"electionId\":29}");
        send(UUID.randomUUID(), "EleccionCerrada", "{\"electionId\":29}");
        UUID late = UUID.randomUUID();

        send(opened, "EleccionAbierta", "{\"electionId\":29}");
        send(late, "EleccionAbierta", "{\"electionId\":29}");

        await().until(() -> output.getAll().contains("Evento procesado: EleccionAbierta " + late));
        assertThat(output.getAll()).contains("Evento repetido, se descarta: EleccionAbierta " + opened);
        assertThat(statusOf(29)).isEqualTo(ElectionStatus.CERRADA);
    }

    @Test
    void anOpeningThatArrivesBeforeItsElectionIsRetriedInsteadOfLost() {
        send(UUID.randomUUID(), "EleccionAbierta", "{\"electionId\":30}");
        programDirectly(30);

        await().until(() -> statusOf(30) == ElectionStatus.ABIERTA);
    }

    @Test
    void copiesTheEnrolledCitizenOnceEvenIfTheEventRepeats(CapturedOutput output) {
        UUID event = UUID.randomUUID();
        String enrolled = """
                {"electionId":28,"citizenAccountId":61,"tableId":4,"centerName":"Escuela Central",
                "centerAddress":"Zona 1","tableCode":"M-1","municipalityCode":"0101"}""";

        send(event, "EmpadronamientoConfirmado", enrolled);
        send(event, "EmpadronamientoConfirmado", enrolled);

        await().until(() -> output.getAll().contains(
                "Evento repetido, se descarta: EmpadronamientoConfirmado " + event));
        assertThat(voters.findVoter(28L, 61L)).contains(new EnrolledVoter(28L, 61L, 4L,
                new MunicipalityCode("0101")));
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

    private ElectionStatus statusOf(long electionId) {
        return jdbc.sql("SELECT status FROM voting.election_copies WHERE election_id = :id")
                .param("id", electionId).query(ElectionStatus.class).single();
    }

    // Llega mientras el consumidor espera para reintentar la apertura
    private void programDirectly(long electionId) {
        jdbc.sql("""
                INSERT INTO voting.election_copies (election_id, code, name, closes_at, status)
                VALUES (:id, :code, 'Elecciones', now() + interval '1 hour', 'PROGRAMADA')
                """).param("id", electionId).param("code", "GT-" + electionId).update();
    }

    private void program(long electionId) {
        send(UUID.randomUUID(), "EleccionProgramada", """
                {"electionId":%1$d,"code":"GT-%1$d","name":"Elecciones %1$d",
                "enrollmentDeadline":"2028-05-01T06:00:00Z","startsAt":"2028-06-18T13:00:00Z",
                "closesAt":"2028-06-19T00:00:00Z","options":[
                {"candidacyId":1,"position":"PRESIDENCIA","municipalityCode":null,
                "candidateNames":"Ana López y Juan Soto","partyName":"Partido Azul","partyAcronym":"PAZ"},
                {"candidacyId":2,"position":"ALCALDIA","municipalityCode":"0101",
                "candidateNames":"Luis Pérez","partyName":"Partido Azul","partyAcronym":"PAZ"}]}
                """.formatted(electionId));
    }

    private void send(UUID event, String type, String data) {
        String envelope = """
                {"eventId":"%s","type":"%s","version":1,"occurredAt":"2028-04-01T06:00:00Z","data":%s}
                """.formatted(event, type, data);
        rabbit.send(EventTopology.EXCHANGE, type, MessageBuilder.withBody(envelope.getBytes(StandardCharsets.UTF_8))
                .setContentType(MessageProperties.CONTENT_TYPE_JSON).build());
    }
}
