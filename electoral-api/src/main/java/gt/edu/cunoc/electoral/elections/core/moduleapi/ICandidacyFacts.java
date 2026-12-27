package gt.edu.cunoc.electoral.elections.core.moduleapi;

import java.util.List;
import java.util.Set;

// Hechos de candidaturas que necesita elections y proporciona partidos
public interface ICandidacyFacts {
    boolean hasActiveMayorCandidacies(Long electionId, String municipalityCode);

    boolean hasApprovedPresidentialCandidacy(Long electionId);

    Set<String> municipalitiesWithApprovedMayorCandidacy(Long electionId);

    List<ApprovedCandidacy> approvedCandidacies(Long electionId);
}
