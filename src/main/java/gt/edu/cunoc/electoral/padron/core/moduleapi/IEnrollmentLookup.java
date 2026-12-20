package gt.edu.cunoc.electoral.padron.core.moduleapi;

import java.util.Optional;

// Consulta del padrón para voting: dónde vota un ciudadano, sin exponer sus datos personales
public interface IEnrollmentLookup {
    Optional<VoterPlacement> findVoter(Long electionId, Long citizenAccountId);
}
