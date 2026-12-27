package gt.edu.cunoc.electoral;

import org.springframework.jdbc.core.simple.JdbcClient;

// Datos de partida por SQL para pruebas de integración que cruzan módulos: una elección lista para
// programar (plazo de candidaturas vencido), un centro con su mesa y candidaturas aprobadas
public final class ElectionFixtures {
    private final JdbcClient jdbc;

    public ElectionFixtures(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Long electionReadyToSchedule(String code) {
        return jdbc.sql("""
                INSERT INTO elections.elections (code, name, status, party_deadline, candidacy_deadline,
                    enrollment_deadline, starts_at, closes_at)
                VALUES (:code, 'Generales 2027', 'CONFIGURACION', now() - interval '3 days',
                    now() - interval '2 days', now() + interval '10 days', now() + interval '20 days',
                    now() + interval '21 days')
                RETURNING id
                """).param("code", code).query(Long.class).single();
    }

    public void centerWithTable(Long electionId, String municipalityCode, int capacity) {
        Long centerId = jdbc.sql("""
                INSERT INTO elections.voting_centers (election_id, code, name, address, department_code,
                    municipality_code)
                VALUES (:electionId, 'C-1', 'Escuela Central', '6a avenida, zona 1', :department, :municipality)
                RETURNING id
                """).param("electionId", electionId).param("department", municipalityCode.substring(0, 2))
                .param("municipality", municipalityCode).query(Long.class).single();
        jdbc.sql("INSERT INTO elections.voting_tables (center_id, code, capacity) VALUES (:centerId, 'M-1', :capacity)")
                .param("centerId", centerId).param("capacity", capacity).update();
    }

    public Long approvedParty(Long electionId, String acronym, long representativeAccountId) {
        return jdbc.sql("""
                INSERT INTO partidos.parties (election_id, name, acronym, phone, representative_account_id,
                    representative_cui, logo_file_id, legal_document_file_id, status)
                VALUES (:electionId, :name, :acronym, '55554444', :representative, lpad(:representative::text, 13, '0'),
                    :logo, :document, 'APROBADO')
                RETURNING id
                """).param("electionId", electionId).param("name", "Partido " + acronym).param("acronym", acronym)
                .param("representative", representativeAccountId).param("logo", file("LOGO", "image/png"))
                .param("document", file("LEGAL_DOCUMENT", "application/pdf")).query(Long.class).single();
    }

    public Long approvedCandidacy(Long electionId, Long partyId, String position, String municipalityCode,
            String candidateNames) {
        return jdbc.sql("""
                INSERT INTO partidos.candidacies (party_id, election_id, position, municipality_code, candidate_cui,
                    candidate_names, birth_date, photo_file_id, legal_document_file_id, status)
                VALUES (:partyId, :electionId, :position, :municipality, :cui, :names, DATE '1980-01-01',
                    :photo, :document, 'APROBADO')
                RETURNING id
                """).param("partyId", partyId).param("electionId", electionId).param("position", position)
                .param("municipality", municipalityCode).param("cui", candidateCui()).param("names", candidateNames)
                .param("photo", file("PHOTO", "image/png")).param("document", file("LEGAL_DOCUMENT", "application/pdf"))
                .query(Long.class).single();
    }

    // Como la deja EnrolledVotersListener al recibir EmpadronamientoConfirmado
    public void enrolledVoter(Long electionId, long citizenAccountId, String municipalityCode) {
        jdbc.sql("""
                INSERT INTO voting.enrolled_voters (election_id, citizen_account_id, table_id, municipality_code)
                VALUES (:electionId, :citizenAccountId, 1, :municipality)
                """).param("electionId", electionId).param("citizenAccountId", citizenAccountId)
                .param("municipality", municipalityCode).update();
    }

    private Long file(String kind, String contentType) {
        return jdbc.sql("""
                INSERT INTO partidos.stored_files (object_key, kind, content_type, size_bytes, created_at)
                VALUES (gen_random_uuid()::text, :kind, :contentType, 10, now())
                RETURNING id
                """).param("kind", kind).param("contentType", contentType).query(Long.class).single();
    }

    private String candidateCui() {
        return jdbc.sql("SELECT lpad((floor(random() * 1e12))::bigint::text, 13, '7')").query(String.class).single();
    }
}
