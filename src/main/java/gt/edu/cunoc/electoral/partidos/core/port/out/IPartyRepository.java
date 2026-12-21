package gt.edu.cunoc.electoral.partidos.core.port.out;

import gt.edu.cunoc.electoral.partidos.domain.Party;
import java.util.Optional;

// Partidos de una elección; lock bloquea la fila para cambiar su estado
public interface IPartyRepository {
    Long electionOf(Long partyId);

    Party get(Long id);

    Party lock(Long id);

    Optional<Party> findActiveByRepresentative(Long electionId, Long representativeAccountId);

    Party save(Party party);
}
