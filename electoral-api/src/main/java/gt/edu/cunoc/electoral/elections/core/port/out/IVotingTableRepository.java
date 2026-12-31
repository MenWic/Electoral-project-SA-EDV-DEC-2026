package gt.edu.cunoc.electoral.elections.core.port.out;

import gt.edu.cunoc.electoral.elections.domain.VotingTable;
import java.util.Optional;

// Mesas de un centro, con su cupo
public interface IVotingTableRepository {

    VotingTable save(VotingTable table);

    Optional<VotingTable> findByCode(Long centerId, String code);

    // Bloqueo exclusivo: quien reserva o libera en esta mesa espera su turno; las demás mesas siguen libres
    Optional<VotingTable> findByIdForUpdate(Long id);

    void delete(VotingTable table);
}
