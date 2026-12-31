package gt.edu.cunoc.electoral.notifications.infrastructure.messaging;

import gt.edu.cunoc.electoral.TestTokens;
import gt.edu.cunoc.electoral.TestcontainersConfiguration;
import gt.edu.cunoc.electoral.notifications.core.port.out.IEmailSender;
import gt.edu.cunoc.electoral.shared.messaging.EventTopology;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.amqp.core.AmqpAdmin;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// De la cola al correo con RabbitMQ y PostgreSQL reales; solo el SMTP está sustituido
// Los mensajes se escriben a mano: son el contrato JSON entre servicios, no una clase compartida
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class NotificationsListenerIntegrationTests {
    private static final String EMAIL = "avisos@example.org";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private RabbitTemplate rabbit;

    @Autowired
    private AmqpAdmin broker;

    @MockitoBean
    private IEmailSender sender;

    @BeforeEach
    void clear() {
        jdbc.sql("TRUNCATE notifications.notifications, notifications.contacts, messaging.processed_events").update();
        broker.purgeQueue(EventTopology.FAILED_QUEUE);
    }

    @Test
    void aRepeatedEventProducesOneRecordAndOneEmail(CapturedOutput output) {
        UUID event = UUID.randomUUID();
        registerContact();

        sendReview(event);
        sendReview(event);

        await().until(() -> output.getAll().contains("Evento repetido, se descarta: RevisionResuelta " + event));
        await().until(() -> countWithStatus("ENVIADA") == 1);
        assertThat(count("notifications.notifications")).isEqualTo(1);
        verify(sender, times(1)).send(eq(EMAIL), anyString(), anyString());
    }

    @Test
    void deliversOutsideATransactionAndShowsTheResultToTheAdministrator() throws Exception {
        doAnswer(invocation -> {
            assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
            return null;
        }).when(sender).send(anyString(), anyString(), anyString());
        registerContact();

        sendReview(UUID.randomUUID());

        await().until(() -> countWithStatus("ENVIADA") == 1);
        mvc.perform(get("/api/v1/notifications").with(TestTokens.admin(1))
                        .param("kind", "PARTY_REVIEW").param("status", "ENVIADA"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].recipient").value(EMAIL))
                .andExpect(jsonPath("$[0].attempts").value(1)).andExpect(jsonPath("$[0].body").doesNotExist());
    }

    @Test
    void retriesUntilTheProviderReturns() {
        doThrow(new IllegalStateException("SMTP")).doNothing().when(sender).send(anyString(), anyString(), anyString());
        registerContact();

        sendReview(UUID.randomUUID());

        await().until(() -> countWithStatus("ENVIADA") == 1);
        assertThat(attempts()).isEqualTo(2);
    }

    @Test
    void givesUpAfterTheMaximumOfAttempts() {
        doThrow(new IllegalStateException("SMTP")).when(sender).send(anyString(), anyString(), anyString());
        registerContact();

        sendReview(UUID.randomUUID());

        await().until(() -> countWithStatus("FALLIDA") == 1);
        assertThat(attempts()).isEqualTo(3);
        verify(sender, times(3)).send(eq(EMAIL), anyString(), anyString());
    }

    @Test
    void anUnreadableEventEndsInTheFailedQueueWithoutBeingMarkedAsProcessed() {
        send("RevisionResuelta", UUID.randomUUID(), """
                {"requestType": "DESCONOCIDO", "requestId": 3, "representativeAccountId": 7}
                """);

        await().until(() -> rabbit.receive(EventTopology.FAILED_QUEUE) != null);
        assertThat(count("messaging.processed_events")).isZero();
        assertThat(count("notifications.notifications")).isZero();
    }

    private void registerContact() {
        send("CuentaRegistrada", UUID.randomUUID(), """
                {"accountId": 7, "email": "%s"}
                """.formatted(EMAIL));
    }

    private void sendReview(UUID eventId) {
        send("RevisionResuelta", eventId, """
                {"requestType": "PARTY", "requestId": 3, "representativeAccountId": 7, "subjectName": "Horizonte",
                 "position": null, "newStatus": "APROBADO", "reason": null, "campoNuevo": "se ignora"}
                """);
    }

    private void send(String type, UUID eventId, String data) {
        String envelope = """
                {"eventId": "%s", "type": "%s", "version": 1, "occurredAt": "2026-12-27T10:00:00Z", "data": %s}
                """.formatted(eventId, type, data);
        rabbit.send(EventTopology.EXCHANGE, type, MessageBuilder.withBody(envelope.getBytes(StandardCharsets.UTF_8))
                .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                .setHeader("X-Trace-Id", "traza-de-prueba").build());
    }

    private long countWithStatus(String status) {
        return jdbc.sql("SELECT COUNT(*) FROM notifications.notifications WHERE status = :status")
                .param("status", status).query(Long.class).single();
    }

    private long count(String table) {
        return jdbc.sql("SELECT COUNT(*) FROM " + table).query(Long.class).single();
    }

    private int attempts() {
        return jdbc.sql("SELECT attempts FROM notifications.notifications").query(Integer.class).single();
    }
}
