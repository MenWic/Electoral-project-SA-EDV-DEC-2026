package gt.edu.cunoc.electoral.notifications;

import gt.edu.cunoc.electoral.TestTokens;
import gt.edu.cunoc.electoral.TestcontainersConfiguration;
import gt.edu.cunoc.electoral.notifications.core.port.out.IEmailSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.ArgumentMatchers.anyString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

// Revisión real con PostgreSQL y transporte SMTP sustituido. El correo es asíncrono, por eso se espera su registro
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class NotificationIntegrationTests {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @MockitoBean
    private IEmailSender sender;

    private String party;

    @BeforeEach
    void registerParty() throws Exception {
        jdbc.sql("TRUNCATE elections.elections, partidos.stored_files, partidos.review_records, "
                + "notifications.notifications CASCADE").update();
        String cui = "2884964280101";
        jdbc.sql("DELETE FROM identity.accounts WHERE cui = :cui").param("cui", cui).update();
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"cui":"2884964280101","email":"avisos@example.org","password":"clave-demo-77"}
                """)).andExpect(status().isCreated());
        Long owner = jdbc.sql("SELECT id FROM identity.accounts WHERE cui = :cui")
                .param("cui", cui).query(Long.class).single();
        mvc.perform(post("/api/v1/elections").with(TestTokens.admin(1)).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"code":"GT-B7","name":"Prueba de correo","partyDeadline":"2090-01-01T12:00:00",
                         "candidacyDeadline":"2090-02-01T12:00:00","enrollmentDeadline":"2090-03-01T12:00:00",
                         "startsAt":"2090-04-01T07:00:00","closesAt":"2090-04-01T18:00:00"}
                        """)).andExpect(status().isCreated());
        party = mvc.perform(multipart("/api/v1/elections/GT-B7/parties").file("logo", new byte[]{-119, 80, 78, 71})
                .file("legalDocument", new byte[]{37, 80, 68, 70}).param("name", "Horizonte")
                .param("acronym", "HZ").param("phone", "12345678").with(TestTokens.citizen(owner, cui)))
                .andExpect(status().isCreated()).andReturn().getResponse().getHeader("Location");
    }

    private void approve() throws Exception {
        mvc.perform(post(party + "/reviews").with(TestTokens.reviewer(2)).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"decision":"APPROVE"}
                        """)).andExpect(status().isOk());
    }

    @Test
    void preservesApprovalOnFailure() throws Exception {
        doThrow(new IllegalStateException("SMTP")).when(sender).send(anyString(), anyString(), anyString());
        approve();
        assertThat(jdbc.sql("SELECT status FROM partidos.parties").query(String.class).single()).isEqualTo("APROBADO");
        await().untilAsserted(() -> assertThat(jdbc.sql("SELECT status FROM notifications.notifications")
                .query(String.class).list()).containsExactly("FALLIDA"));
    }

    @Test
    void deliversOutsideTransaction() throws Exception {
        doAnswer(invocation -> {
            assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
            return null;
        }).when(sender).send(anyString(), anyString(), anyString());
        approve();
        await().until(() -> jdbc.sql("SELECT COUNT(*) FROM notifications.notifications WHERE status = 'ENVIADA'")
                .query(Long.class).single() == 1);
        mvc.perform(get("/api/v1/notifications").with(TestTokens.admin(1))
                .param("kind", "PARTY_REVIEW").param("status", "ENVIADA"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].recipient").value("avisos@example.org"))
                .andExpect(jsonPath("$[0].attempts").value(1)).andExpect(jsonPath("$[0].body").doesNotExist());
    }
}
