package gt.edu.cunoc.electoral.partidos.core.port.out;

import gt.edu.cunoc.electoral.partidos.domain.Party;
import java.util.Optional;

// Acceso a partidos y bloqueo para cambiar su estado.
public interface IPartyRepository {
    Long partyElection(Long id);

    Party get(Long id);

    Party lock(Long id);

    Optional<Party> active(Long electionId, Long representative);

    Party save(Party party);
}
