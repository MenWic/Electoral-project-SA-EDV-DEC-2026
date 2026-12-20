package gt.edu.cunoc.electoral.identity.infrastructure.persistence;

import gt.edu.cunoc.electoral.FakeCivilRegistryConfiguration;
import gt.edu.cunoc.electoral.TestcontainersConfiguration;
import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.CitizenRecord;
import gt.edu.cunoc.electoral.identity.core.moduleapi.IAccountLookup;
import gt.edu.cunoc.electoral.shared.persistence.ConstraintNames;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import tools.jackson.databind.ObjectMapper;

// Registro, autenticación y unicidad con PostgreSQL y el registro civil de prueba.
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AccountIntegrationTests {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private JwtDecoder decoder;

    @Autowired
    private IAccountLookup contacts;

    @Test
    void registersThenSignsIn() throws Exception {
        String cui = "2100000010101";
        FakeCivilRegistryConfiguration.given(new CitizenRecord(cui, "Ana", "Prueba",
                LocalDate.of(1990, 1, 1), "09", "0901", true));
        String body = """
                {"cui":"%s","email":"ana@example.org","password":"clave-demo"}
                """.formatted(cui);
        String response = mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(response).get("id").asLong();
        assertEquals("ana@example.org", contacts.contactOf(id).orElseThrow().email());

        var jwt = decoder.decode(login(cui, "clave-demo"));
        assertEquals(Long.toString(id), jwt.getSubject());
        assertEquals("CITIZEN", jwt.getClaimAsString("role"));
        assertEquals(cui, jwt.getClaimAsString("cui"));
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void staffTokensOmitCitizenIdentifier() throws Exception {
        var admin = decoder.decode(login("admin", "solo-desarrollo-admin"));
        assertEquals("ADMIN", admin.getClaimAsString("role"));
        assertNull(admin.getClaimAsString("cui"));
        assertEquals("REVIEWER", decoder.decode(login("revisor1", "clave-demo-1")).getClaimAsString("role"));
    }

    @Test
    void verifiesUniqueConstraintByName() {
        String statement = """
                INSERT INTO identity.accounts(role, cui, email, password_hash, created_at)
                VALUES ('CITIZEN', :cui, 'test@example.org', 'ficticio', CURRENT_TIMESTAMP)
                """;
        String cui = "2100000020101";
        jdbc.sql(statement).param("cui", cui).update();
        var violation = assertThrows(DataIntegrityViolationException.class,
                () -> jdbc.sql(statement).param("cui", cui).update());
        assertTrue(ConstraintNames.matches(violation, "uk_accounts_cui"));
    }

    private String login(String identifier, String password) throws Exception {
        String response = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"identifier":"%s","password":"%s"}
                                """.formatted(identifier, password)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600))
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(response).get("accessToken").asText();
    }
}
