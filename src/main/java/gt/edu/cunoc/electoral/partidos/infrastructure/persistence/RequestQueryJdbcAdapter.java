package gt.edu.cunoc.electoral.partidos.infrastructure.persistence;

import gt.edu.cunoc.electoral.partidos.core.moduleapi.ApprovedCandidacy;
import gt.edu.cunoc.electoral.partidos.core.port.out.IRequestQueryRepository;
import gt.edu.cunoc.electoral.partidos.core.readmodel.CandidacyView;
import gt.edu.cunoc.electoral.partidos.core.readmodel.PartyView;
import gt.edu.cunoc.electoral.partidos.domain.Position;
import gt.edu.cunoc.electoral.partidos.domain.ReviewStatus;
import java.util.List;
import java.util.Set;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// Lecturas parametrizadas del esquema de partidos, con orden estable por id
@Component
class RequestQueryJdbcAdapter implements IRequestQueryRepository {
    private final JdbcClient jdbc;

    RequestQueryJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean isPartyTaken(Long electionId, Long excludedId, String name, String acronym,
            Long representativeAccountId) {
        return jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM partidos.parties WHERE election_id = :election AND id <> :excluded
                    AND status <> 'RECHAZADO' AND (lower(btrim(name)) = lower(:name)
                    OR lower(btrim(acronym)) = lower(:acronym) OR representative_account_id = :representative))
                """).param("election", electionId).param("excluded", excludedId == null ? 0L : excludedId)
                .param("name", name.strip()).param("acronym", acronym.strip())
                .param("representative", representativeAccountId).query(Boolean.class).single();
    }

    @Override
    public boolean isCandidacyTaken(Long electionId, Long excludedId, String candidateCui, Position position,
            String municipalityCode, Long partyId) {
        return jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM partidos.candidacies WHERE election_id = :election AND id <> :excluded
                    AND status <> 'RECHAZADO' AND (candidate_cui = :cui OR (party_id = :party
                    AND position = :position AND (position = 'PRESIDENCIA' OR municipality_code = :municipality))))
                """).param("election", electionId).param("excluded", excludedId == null ? 0L : excludedId)
                .param("cui", candidateCui).param("party", partyId).param("position", position.name())
                .param("municipality", municipalityCode).query(Boolean.class).single();
    }

    @Override
    public boolean hasActiveMayorCandidacy(Long election, String municipality) {
        return jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM partidos.candidacies WHERE election_id=:e
                    AND position='ALCALDIA' AND municipality_code=:m AND status <> 'RECHAZADO')
                """).param("e", election).param("m", municipality).query(Boolean.class).single();
    }

    @Override
    public boolean hasApprovedPresidentialCandidacy(Long election) {
        return jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM partidos.candidacies WHERE election_id=:e
                    AND position='PRESIDENCIA' AND status='APROBADO')
                """).param("e", election).query(Boolean.class).single();
    }

    @Override
    public Set<String> municipalitiesWithApprovedMayor(Long election) {
        return jdbc.sql("""
                SELECT DISTINCT municipality_code FROM partidos.candidacies
                WHERE election_id=:e AND position='ALCALDIA' AND status='APROBADO'
                """).param("e", election).query(String.class).set();
    }

    @Override
    public List<ApprovedCandidacy> approvedCandidacies(Long election) {
        return jdbc.sql("""
                SELECT c.id AS candidacy_id, c.position, c.municipality_code, c.candidate_names, c.party_id,
                    p.name AS party_name, p.acronym AS party_acronym
                FROM partidos.candidacies c JOIN partidos.parties p ON p.id=c.party_id
                WHERE c.election_id=:e AND c.status='APROBADO' AND p.status='APROBADO' ORDER BY c.id
                """).param("e", election).query(ApprovedCandidacy.class).list();
    }

    @Override
    public List<PartyView> listParties(Long election, ReviewStatus status, Long owner, int page, int size) {
        return jdbc.sql("""
                SELECT id,name,acronym,phone,status FROM partidos.parties WHERE election_id=:e
                AND status=coalesce(:status,status)
                AND representative_account_id=coalesce(:owner,representative_account_id)
                ORDER BY id LIMIT :size OFFSET :offset
                """).param("e", election).param("status", name(status)).param("owner", owner)
                .param("size", size).param("offset", (long) page * size).query(PartyView.class).list();
    }

    @Override
    public List<CandidacyView> listCandidacies(Long election, ReviewStatus status, Long owner, Position position,
            String municipality, int page, int size) {
        return jdbc.sql("""
                SELECT c.id,c.party_id,c.candidate_names,c.position,c.municipality_code,c.status
                FROM partidos.candidacies c JOIN partidos.parties p ON p.id=c.party_id
                WHERE c.election_id=:e AND c.status=coalesce(:status,c.status)
                AND p.representative_account_id=coalesce(:owner,p.representative_account_id)
                AND c.position=coalesce(:position,c.position)
                AND (cast(:municipality AS varchar) IS NULL OR c.municipality_code=:municipality)
                ORDER BY c.id LIMIT :size OFFSET :offset
                """).param("e", election).param("status", name(status)).param("owner", owner)
                .param("position", name(position)).param("municipality", municipality)
                .param("size", size).param("offset", (long) page * size).query(CandidacyView.class).list();
    }

    private static String name(Enum<?> value) {
        return value == null ? null : value.name();
    }
}
