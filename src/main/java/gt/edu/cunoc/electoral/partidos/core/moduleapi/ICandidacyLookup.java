package gt.edu.cunoc.electoral.partidos.core.moduleapi;

import java.util.List;

// Consulta de opciones aprobadas para voting.
public interface ICandidacyLookup {
    List<ApprovedCandidacy> approvedCandidacies(Long electionId);
}
