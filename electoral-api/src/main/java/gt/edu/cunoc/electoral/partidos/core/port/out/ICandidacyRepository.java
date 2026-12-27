package gt.edu.cunoc.electoral.partidos.core.port.out;

import gt.edu.cunoc.electoral.partidos.domain.Candidacy;

// Candidaturas de una elección; lock bloquea la fila para cambiar su estado
public interface ICandidacyRepository {
    Long electionOf(Long candidacyId);

    Candidacy get(Long id);

    Candidacy lock(Long id);

    Candidacy save(Candidacy candidacy);
}
