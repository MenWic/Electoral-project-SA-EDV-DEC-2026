package gt.edu.cunoc.electoral.partidos;

import gt.edu.cunoc.electoral.FakeCivilRegistryConfiguration;
import gt.edu.cunoc.electoral.TestTokens;
import gt.edu.cunoc.electoral.TestcontainersConfiguration;
import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.CitizenRecord;
import gt.edu.cunoc.electoral.shared.persistence.ConstraintNames;
import java.time.LocalDate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Verifica autorización, historial y restricciones en PostgreSQL con archivos en memoria
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PartidosIntegrationTests {
    private static final String BASE = "/api/v1/elections/GT-B4";
    private static final String OWNER = "1234567890101";
    private static final byte[] PNG = {-119, 80, 78, 71, 13, 10, 26, 10};
    private static final byte[] PDF = {37, 80, 68, 70, 45, 49};
    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcClient jdbc;

    @BeforeEach
    void createElection() throws Exception {
        jdbc.sql("TRUNCATE elections.elections, partidos.review_records, partidos.stored_files CASCADE").update();
        mvc.perform(post("/api/v1/elections").with(TestTokens.admin(1)).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code":"GT-B4","name":"Elección de prueba","partyDeadline":"2090-01-01T12:00:00",
                                 "candidacyDeadline":"2090-02-01T12:00:00","enrollmentDeadline":"2090-03-01T12:00:00",
                                 "startsAt":"2090-04-01T07:00:00","closesAt":"2090-04-01T18:00:00"}
                                """))
                .andExpect(status().isCreated());
    }

    @Test
    void protectsNamesAndReleasesRejectedParty() throws Exception {
        String url = registered();
        party("   eSpERanZa ", "OTR", 12, PNG).andExpect(status().isConflict());
        var violation = assertThrows(DataIntegrityViolationException.class, () -> jdbc.sql("""
                INSERT INTO partidos.parties(election_id,name,acronym,phone,representative_account_id,
                    representative_cui,logo_file_id,legal_document_file_id,status)
                SELECT election_id,' ESPERANZA ','OTR',phone,12,'1234567810101',logo_file_id,
                    legal_document_file_id,'PENDIENTE' FROM partidos.parties
                """).update());
        assertTrue(ConstraintNames.matches(violation, "uk_parties_name"));
        review(url, "REJECT");
        party("Esperanza", "OTR", 12, PNG).andExpect(status().isCreated());
    }

    @Test
    void protectsPrivateResourcesAndKeepsHistory() throws Exception {
        String url = registered();
        mvc.perform(get(url)).andExpect(status().isNotFound());
        mvc.perform(get(url + "/legal-document")).andExpect(status().isNotFound());
        mvc.perform(get(url + "/legal-document").with(TestTokens.reviewer(2))).andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=documento.pdf"));
        review(url, "OBSERVE");
        correct(url, 22).andExpect(status().isForbidden());
        correct(url, 7).andExpect(status().isOk());
        review(url, "APPROVE");
        mvc.perform(get(url).with(TestTokens.reviewer(2))).andExpect(jsonPath("$.history.length()").value(4));
        mvc.perform(get(url)).andExpect(status().isOk()).andExpect(jsonPath("$.history").doesNotExist())
                .andExpect(jsonPath("$.representativeCui").doesNotExist());
        mvc.perform(get(url + "/legal-document")).andExpect(status().isNotFound());
        mvc.perform(get(url + "/logo")).andExpect(status().isOk()).andExpect(content().bytes(PNG));
        mvc.perform(get(BASE + "/parties?status=PENDIENTE")).andExpect(status().isForbidden());
        mvc.perform(get(BASE + "/my-requests").with(TestTokens.citizen(7, OWNER)))
                .andExpect(jsonPath("$.parties[0].history.length()").value(4));
    }

    @Test
    void savesTheResolvedReviewForTheRepresentativeWithoutCui() throws Exception {
        String url = registered();
        review(url, "REJECT");
        String envelope = jdbc.sql("""
                SELECT envelope FROM messaging.outbox_events WHERE type = 'RevisionResuelta' ORDER BY id DESC LIMIT 1
                """).query(String.class).single();
        assertTrue(envelope.contains("\"requestType\":\"PARTY\""));
        assertTrue(envelope.contains("\"representativeAccountId\":7"));
        assertTrue(envelope.contains("\"newStatus\":\"RECHAZADO\""));
        assertFalse(envelope.contains(OWNER));
    }

    @Test
    void onlyOneReviewerDecidesWhenManyReviewTheSamePartyAtTheSameTime() throws Exception {
        String url = registered();

        assertEquals(1, acceptedWhenReviewedAtTheSameTime(url, 8));
        assertEquals(1, reviewsOf("PARTY"));
    }

    @Test
    void onlyOneReviewerDecidesWhenManyReviewTheSameCandidacyAtTheSameTime() throws Exception {
        review(registered(), "APPROVE");
        String nomination = location(nominate("8888888880101", null));

        assertEquals(1, acceptedWhenReviewedAtTheSameTime(nomination, 8));
        assertEquals(1, reviewsOf("CANDIDACY"));
    }

    @Test
    void validatesBytesAndRole() throws Exception {
        party("Esperanza", "ESP", 7, PDF).andExpect(status().is(422));
        party("Esperanza", "ESP", 7, new byte[2097153]).andExpect(status().is(413));
        mvc.perform(post(BASE + "/parties")).andExpect(status().isUnauthorized());
        mvc.perform(multipart(BASE + "/parties")
                        .file("logo", PNG).file("legalDocument", PDF).param("name", "Esperanza")
                        .param("acronym", "ESP").param("phone", "12345678").with(TestTokens.admin(1)))
                .andExpect(status().isForbidden());
    }

    @Test
    void enforcesEligibilityAndPresidentialUniqueness() throws Exception {
        String url = registered();
        nominate("8888888880101", null).andExpect(status().is(422));
        review(url, "APPROVE");
        nominate(OWNER, null).andExpect(status().is(422));
        nominate("9999999990001", null).andExpect(status().isServiceUnavailable());
        FakeCivilRegistryConfiguration.given(new CitizenRecord("8888888810101", "Ana", "Prueba",
                LocalDate.of(1990, 1, 1), "09", "0901", false));
        FakeCivilRegistryConfiguration.given(new CitizenRecord("8888888820101", "Ana", "Prueba",
                LocalDate.of(2080, 1, 1), "09", "0901", true));
        nominate("8888888810101", null).andExpect(status().is(422));
        nominate("8888888820101", null).andExpect(status().is(422));
        String nomination = location(nominate("8888888880101", null));
        nominate("7777777770101", null).andExpect(status().isConflict());
        review(nomination, "APPROVE");
        mvc.perform(get(nomination)).andExpect(status().isOk()).andExpect(jsonPath("$.candidateCui").doesNotExist())
                .andExpect(jsonPath("$.birthDate").doesNotExist());
        mvc.perform(get(nomination + "/photo")).andExpect(content().bytes(PNG));
        mvc.perform(get(nomination + "/legal-document")).andExpect(status().isNotFound());
        mvc.perform(get(BASE + "/candidacies?position=PRESIDENCIA")).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void preventsRemovalOrMoveOfLastCenterWithActiveMayor() throws Exception {
        review(registered(), "APPROVE");
        nominate("5555555550101", "0901").andExpect(status().is(422));
        mvc.perform(post(BASE + "/centers").with(TestTokens.admin(1)).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"code":"C-01","name":"Central","address":"Zona 1","departmentCode":"09","municipalityCode":"0901"}
                        """)).andExpect(status().isCreated());
        String nomination = location(nominate("5555555550101", "0901"));
        mvc.perform(delete(BASE + "/centers/C-01").with(TestTokens.admin(1))).andExpect(status().isConflict());
        mvc.perform(put(BASE + "/centers/C-01").with(TestTokens.admin(1)).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"Central","address":"Zona 1","departmentCode":"01","municipalityCode":"0101"}
                        """)).andExpect(status().isConflict());
        mvc.perform(get(BASE + "/centers").with(TestTokens.admin(1)))
                .andExpect(jsonPath("$[0].code").value("C-01"));
        review(nomination, "REJECT");
        mvc.perform(delete(BASE + "/centers/C-01").with(TestTokens.admin(1))).andExpect(status().isNoContent());
    }

    private ResultActions party(String name, String acronym, long owner, byte[] logo) throws Exception {
        return mvc.perform(multipart(BASE + "/parties").file(new MockMultipartFile("logo", "fake.png", "image/png", logo))
                .file("legalDocument", PDF).param("name", name).param("acronym", acronym).param("phone", "12345678")
                .with(TestTokens.citizen(owner, owner == 7 ? OWNER : "1234567810101")));
    }

    private String registered() throws Exception {
        return location(party("Esperanza", "ESP", 7, PNG));
    }

    private String location(ResultActions result) throws Exception {
        return result.andExpect(status().isCreated()).andReturn().getResponse().getHeader("Location");
    }

    private ResultActions correct(String url, long owner) throws Exception {
        return mvc.perform(multipart(HttpMethod.PUT, url).param("name", "Esperanza corregida")
                .param("acronym", "ESP").param("phone", "22222222").with(TestTokens.citizen(owner, OWNER)));
    }

    private ResultActions nominate(String cui, String municipality) throws Exception {
        var request = multipart(BASE + "/candidacies").file("photo", PNG).file("legalDocument", PDF);
        request.param("candidateCui", cui).param("position", municipality == null ? "PRESIDENCIA" : "ALCALDIA");
        if (municipality != null) {
            request.param("municipalityCode", municipality);
        }
        return mvc.perform(request.with(TestTokens.citizen(7, OWNER)));
    }

    private void review(String url, String decision) throws Exception {
        tryReview(url, decision).andExpect(status().isOk());
    }

    private ResultActions tryReview(String url, String decision) throws Exception {
        return mvc.perform(post(url + "/reviews").with(TestTokens.reviewer(2)).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"decision":"%s","reason":"Revisión de prueba"}
                        """.formatted(decision)));
    }

    private long acceptedWhenReviewedAtTheSameTime(String url, int reviewers) throws Exception {
        var start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(reviewers)) {
            var statuses = IntStream.range(0, reviewers).mapToObj(reviewer -> pool.submit(() -> {
                start.await();
                return tryReview(url, "APPROVE").andReturn().getResponse().getStatus();
            })).toList();
            start.countDown();
            long accepted = 0;
            for (var status : statuses) {
                accepted += status.get() == 200 ? 1 : 0;
            }
            return accepted;
        }
    }

    private long reviewsOf(String requestType) {
        return jdbc.sql("""
                SELECT count(*) FROM partidos.review_records
                WHERE request_type = :requestType AND to_status = 'APROBADO'
                """).param("requestType", requestType).query(Long.class).single();
    }
}
