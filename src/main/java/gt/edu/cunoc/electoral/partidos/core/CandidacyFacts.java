package gt.edu.cunoc.electoral.partidos.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ICandidacyFacts;
import gt.edu.cunoc.electoral.partidos.core.moduleapi.ApprovedCandidacy;
import gt.edu.cunoc.electoral.partidos.core.moduleapi.ICandidacyLookup;
import gt.edu.cunoc.electoral.partidos.core.port.out.IRequestQueries;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

// Proporciona los hechos electorales sin crear dependencias circulares.
@Component
class CandidacyFacts implements ICandidacyFacts, ICandidacyLookup {
    private final IRequestQueries queries;

    CandidacyFacts(IRequestQueries queries) {
        this.queries = queries;
    }

    @Override
    public boolean hasActiveMayorCandidacies(Long electionId, String municipalityCode) {
        return queries.activeMayor(electionId, municipalityCode);
    }

    @Override
    public boolean hasApprovedPresidentialCandidacy(Long electionId) {
        return queries.approvedPresident(electionId);
    }

    @Override
    public Set<String> municipalitiesWithApprovedMayorCandidacy(Long electionId) {
        return queries.approvedMunicipalities(electionId);
    }

    @Override
    public List<ApprovedCandidacy> approvedCandidacies(Long electionId) {
        return queries.approved(electionId);
    }
}
