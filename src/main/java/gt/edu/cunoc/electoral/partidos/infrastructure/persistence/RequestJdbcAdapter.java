package gt.edu.cunoc.electoral.partidos.infrastructure.persistence;

import gt.edu.cunoc.electoral.partidos.core.CandidateFields;
import gt.edu.cunoc.electoral.partidos.core.PartyFields;
import gt.edu.cunoc.electoral.partidos.core.moduleapi.ApprovedCandidacy;
import gt.edu.cunoc.electoral.partidos.core.port.out.IRequestQueries;
import gt.edu.cunoc.electoral.partidos.core.readmodel.CandidateView;
import gt.edu.cunoc.electoral.partidos.core.readmodel.PartyView;
import java.util.List;
import java.util.Set;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// Lecturas parametrizadas del esquema de partidos, con orden estable por id.
@Component
class RequestJdbcAdapter implements IRequestQueries {
    private final JdbcClient jdbc;

    RequestJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean partyConflict(Long election, Long except, PartyFields fields, Long owner) {
        return jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM partidos.parties WHERE election_id=:e AND id<>:id
                    AND status <> 'RECHAZADO' AND (lower(btrim(name))=lower(:name)
                    OR lower(btrim(acronym))=lower(:acronym) OR representative_account_id=:owner))
                """).param("e", election).param("id", except).param("name", fields.name().strip())
                .param("acronym", fields.acronym().strip()).param("owner", owner).query(Boolean.class).single();
    }

    @Override
    public boolean candidateConflict(Long election, Long except, CandidateFields fields, Long party) {
        return jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM partidos.candidacies WHERE election_id=:e AND id<>:id
                    AND status <> 'RECHAZADO' AND (candidate_cui=:cui OR (party_id=:party AND position=:position
                    AND (position='PRESIDENCIA' OR municipality_code=:municipality))))
                """).param("e", election).param("id", except).param("cui", fields.candidateCui())
                .param("party", party).param("position", fields.position().name())
                .param("municipality", fields.municipalityCode()).query(Boolean.class).single();
    }

    @Override
    public boolean activeMayor(Long election, String municipality) {
        return jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM partidos.candidacies WHERE election_id=:e
                    AND position='ALCALDIA' AND municipality_code=:m AND status <> 'RECHAZADO')
                """).param("e", election).param("m", municipality).query(Boolean.class).single();
    }

    @Override
    public boolean approvedPresident(Long election) {
        return jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM partidos.candidacies WHERE election_id=:e
                    AND position='PRESIDENCIA' AND status='APROBADO')
                """).param("e", election).query(Boolean.class).single();
    }

    @Override
    public Set<String> approvedMunicipalities(Long election) {
        return jdbc.sql("""
                SELECT DISTINCT municipality_code FROM partidos.candidacies
                WHERE election_id=:e AND position='ALCALDIA' AND status='APROBADO'
                """).param("e", election).query(String.class).set();
    }

    @Override
    public List<ApprovedCandidacy> approved(Long election) {
        return jdbc.sql("""
                SELECT c.id AS candidacy_id, c.position, c.municipality_code, c.candidate_names, c.party_id,
                    p.name AS party_name, p.acronym AS party_acronym
                FROM partidos.candidacies c JOIN partidos.parties p ON p.id=c.party_id
                WHERE c.election_id=:e AND c.status='APROBADO' AND p.status='APROBADO' ORDER BY c.id
                """).param("e", election).query(ApprovedCandidacy.class).list();
    }

    @Override
    public List<PartyView> parties(Long election, String status, Long owner, int size, long offset) {
        return jdbc.sql("""
                SELECT id,name,acronym,phone,status FROM partidos.parties WHERE election_id=:e
                AND status=coalesce(:status,status) AND representative_account_id=coalesce(:owner,representative_account_id)
                ORDER BY id LIMIT :size OFFSET :offset
                """).param("e", election).param("status", status).param("owner", owner)
                .param("size", size).param("offset", offset).query(PartyView.class).list();
    }

    @Override
    public List<CandidateView> candidates(Long election, String status, Long owner, String position,
            String municipality, int size, long offset) {
        return jdbc.sql("""
                SELECT c.id,c.party_id,c.candidate_names,c.position,c.municipality_code,c.status
                FROM partidos.candidacies c JOIN partidos.parties p ON p.id=c.party_id
                WHERE c.election_id=:e AND c.status=coalesce(:status,c.status)
                AND p.representative_account_id=coalesce(:owner,p.representative_account_id)
                AND c.position=coalesce(:position,c.position)
                AND (cast(:municipality AS varchar) IS NULL OR c.municipality_code=:municipality)
                ORDER BY c.id LIMIT :size OFFSET :offset
                """).param("e", election).param("status", status).param("owner", owner)
                .param("position", position).param("municipality", municipality)
                .param("size", size).param("offset", offset).query(CandidateView.class).list();
    }
}
