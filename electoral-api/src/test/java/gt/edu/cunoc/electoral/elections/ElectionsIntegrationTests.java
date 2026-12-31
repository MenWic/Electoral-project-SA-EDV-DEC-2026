package gt.edu.cunoc.electoral.elections;

import static gt.edu.cunoc.electoral.TestTokens.admin;
import static gt.edu.cunoc.electoral.TestTokens.citizen;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import gt.edu.cunoc.electoral.ElectionFixtures;
import gt.edu.cunoc.electoral.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

// De punta a punta: seguridad por rol, validación, reglas de fase y restricciones con nombre
// Solo puede haber una elección sin publicar, así que cada prueba parte de las tablas vacías
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ElectionsIntegrationTests {
    private static final String ELECTION = """
            {"code": "%s", "name": "Generales 2027",
             "partyDeadline": "2027-01-10T08:00:00", "candidacyDeadline": "2027-02-10T08:00:00",
             "enrollmentDeadline": "2027-05-10T08:00:00", "startsAt": "2027-06-20T07:00:00",
             "closesAt": "2027-06-20T18:00:00"}
            """;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @BeforeEach
    void emptyElections() {
        jdbc.sql("TRUNCATE elections.elections CASCADE").update();
    }

    @Test
    void rejectsCreationWithoutToken() throws Exception {
        createElection("GT-2027", null).andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsCreationByCitizen() throws Exception {
        mvc.perform(post("/api/v1/elections").with(citizen(7, "1234567890101"))
                        .contentType(MediaType.APPLICATION_JSON).content(ELECTION.formatted("GT-2027")))
                .andExpect(status().isForbidden());
    }

    @Test
    void rejectsInvalidBodyWithFieldErrors() throws Exception {
        mvc.perform(post("/api/v1/elections").with(admin(1)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\": \"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isArray());
    }

    @Test
    void createsElectionAndShowsItPublicly() throws Exception {
        createElection("gt-2027", admin(1))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/elections/GT-2027"))
                .andExpect(jsonPath("$.status").value("CONFIGURACION"))
                .andExpect(jsonPath("$.startsAt").value("2027-06-20T07:00:00-06:00"));

        mvc.perform(get("/api/v1/elections/gt-2027"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("GT-2027"));
    }

    @Test
    void rejectsSecondUnpublishedElection() throws Exception {
        createElection("GT-2027", admin(1)).andExpect(status().isCreated());

        createElection("GT-2031", admin(1))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @Test
    void databaseEnforcesSingleUnpublishedElection() {
        insertElection("GT-2027", "CONFIGURACION");

        assertThatThrownBy(() -> insertElection("GT-2031", "PROGRAMADA"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("uk_elections_single_live");
    }

    @Test
    void databaseEnforcesUniqueElectionCode() {
        insertElection("GT-2023", "PUBLICADA");

        assertThatThrownBy(() -> insertElection("GT-2023", "CONFIGURACION"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("uk_elections_code");
    }

    @Test
    void buildsVotingStructureWhileInConfiguration() throws Exception {
        createElection("GT-2027", admin(1)).andExpect(status().isCreated());

        openCenter("C-01", "01", "0101").andExpect(status().isCreated());
        mvc.perform(post("/api/v1/elections/GT-2027/centers/c-01/tables").with(admin(1))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"code\": \"m-1\", \"capacity\": 25}"))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/v1/elections/GT-2027/centers").with(admin(1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("C-01"))
                .andExpect(jsonPath("$[0].capacity").value(25))
                .andExpect(jsonPath("$[0].tables[0].code").value("M-1"));
    }

    @Test
    void rejectsCenterInMunicipalityOutsideItsDepartment() throws Exception {
        createElection("GT-2027", admin(1)).andExpect(status().isCreated());

        openCenter("C-02", "01", "0901").andExpect(status().isUnprocessableContent());
    }

    @Test
    void rejectsDuplicateCenterCode() throws Exception {
        createElection("GT-2027", admin(1)).andExpect(status().isCreated());
        openCenter("C-01", "01", "0101").andExpect(status().isCreated());

        openCenter("c-01", "09", "0901").andExpect(status().isConflict());
    }

    @Test
    void rejectsOpeningAnElectionStillInConfiguration() throws Exception {
        createElection("GT-2027", admin(1)).andExpect(status().isCreated());

        mvc.perform(post("/api/v1/elections/GT-2027/transitions").with(admin(1))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"action\": \"OPEN\"}"))
                .andExpect(status().isConflict());
        assertThat(jdbc.sql("SELECT status FROM elections.elections WHERE code = 'GT-2027'")
                .query(String.class).single()).isEqualTo("CONFIGURACION");
    }

    @Test
    void schedulesAndAnnouncesTheProgrammedElection() throws Exception {
        var fixtures = new ElectionFixtures(jdbc);
        Long electionId = fixtures.electionReadyToSchedule("GT-2027");
        fixtures.centerWithTable(electionId, "0101", 10);
        Long party = fixtures.approvedParty(electionId, "PA", 900L);
        fixtures.approvedCandidacy(electionId, party, "PRESIDENCIA", null, "Ana López");
        fixtures.approvedCandidacy(electionId, party, "ALCALDIA", "0101", "Luis Pérez");

        transition("SCHEDULE").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PROGRAMADA"));

        assertThat(jdbc.sql("""
                SELECT envelope FROM messaging.outbox_events
                 WHERE type = 'EleccionProgramada' ORDER BY id DESC LIMIT 1
                """).query(String.class).single()).contains("\"electionId\":" + electionId,
                        "\"code\":\"GT-2027\"", "\"enrollmentDeadline\"", "\"startsAt\"", "\"closesAt\"",
                        "\"position\":\"PRESIDENCIA\",\"municipalityCode\":null,\"candidateNames\":\"Ana López\"",
                        "\"position\":\"ALCALDIA\",\"municipalityCode\":\"0101\",\"candidateNames\":\"Luis Pérez\"");
        mvc.perform(get("/api/v1/elections/GT-2027/table-occupancy").with(admin(1)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].tableCode").value("M-1"))
                .andExpect(jsonPath("$[0].occupied").value(0)).andExpect(jsonPath("$[0].available").value(10));
    }

    @Test
    void rejectsSchedulingWhenAMunicipalityWithCentersLacksAnApprovedMayor() throws Exception {
        var fixtures = new ElectionFixtures(jdbc);
        Long electionId = fixtures.electionReadyToSchedule("GT-2027");
        fixtures.centerWithTable(electionId, "0101", 10);
        Long party = fixtures.approvedParty(electionId, "PA", 901L);
        fixtures.approvedCandidacy(electionId, party, "PRESIDENCIA", null, "Ana López");

        transition("SCHEDULE").andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("0101")));
    }

    private ResultActions transition(String action) throws Exception {
        return mvc.perform(post("/api/v1/elections/GT-2027/transitions").with(admin(1))
                .contentType(MediaType.APPLICATION_JSON).content("{\"action\": \"" + action + "\"}"));
    }

    private ResultActions createElection(String code, RequestPostProcessor token) throws Exception {
        var request = post("/api/v1/elections").contentType(MediaType.APPLICATION_JSON)
                .content(ELECTION.formatted(code));
        return mvc.perform(token == null ? request : request.with(token));
    }

    private ResultActions openCenter(String code, String department, String municipality) throws Exception {
        return mvc.perform(post("/api/v1/elections/GT-2027/centers").with(admin(1))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"code": "%s", "name": "Escuela Central", "address": "Zona 1",
                         "departmentCode": "%s", "municipalityCode": "%s"}
                        """.formatted(code, department, municipality)));
    }

    private void insertElection(String code, String status) {
        jdbc.sql("""
                INSERT INTO elections.elections (code, name, status, party_deadline, candidacy_deadline,
                    enrollment_deadline, starts_at, closes_at)
                VALUES (:code, 'Prueba', :status, '2027-01-01T00:00:00Z', '2027-02-01T00:00:00Z',
                    '2027-03-01T00:00:00Z', '2027-03-01T00:00:00Z', '2027-03-02T00:00:00Z')
                """).param("code", code).param("status", status).update();
    }
}
