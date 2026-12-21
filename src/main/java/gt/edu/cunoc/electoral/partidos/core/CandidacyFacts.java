package gt.edu.cunoc.electoral.partidos.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ICandidacyFacts;
import gt.edu.cunoc.electoral.partidos.core.moduleapi.ApprovedCandidacy;
import gt.edu.cunoc.electoral.partidos.core.moduleapi.ICandidacyLookup;
import gt.edu.cunoc.electoral.partidos.core.port.out.IRequestQueryRepository;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

// Responde a elections (SPI) y a voting sobre las candidaturas sin que dependan de partidos por dentro
@Component
class CandidacyFacts implements ICandidacyFacts, ICandidacyLookup {
    private final IRequestQueryRepository queries;

    CandidacyFacts(IRequestQueryRepository queries) {
        this.queries = queries;
    }

    @Override
    public boolean hasActiveMayorCandidacies(Long electionId, String municipalityCode) {
        return queries.hasActiveMayorCandidacy(electionId, municipalityCode);
    }

    @Override
    public boolean hasApprovedPresidentialCandidacy(Long electionId) {
        return queries.hasApprovedPresidentialCandidacy(electionId);
    }

    @Override
    public Set<String> municipalitiesWithApprovedMayorCandidacy(Long electionId) {
        return queries.municipalitiesWithApprovedMayor(electionId);
    }

    @Override
    public List<ApprovedCandidacy> approvedCandidacies(Long electionId) {
        return queries.approvedCandidacies(electionId);
    }
}
