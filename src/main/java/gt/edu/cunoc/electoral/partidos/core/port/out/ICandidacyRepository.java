package gt.edu.cunoc.electoral.partidos.core.port.out;

import gt.edu.cunoc.electoral.partidos.domain.Candidacy;

// Acceso a candidaturas de una elección.
public interface ICandidacyRepository {
    Long candidateElection(Long id);

    Candidacy getCandidate(Long id);

    Candidacy lockCandidate(Long id);

    Candidacy save(Candidacy candidate);
}
