package gt.edu.cunoc.electoral.elections.core.port.out;

import gt.edu.cunoc.electoral.elections.domain.VotingTable;
import java.util.Optional;

public interface IVotingTableRepository {

    VotingTable save(VotingTable table);

    Optional<VotingTable> findByCode(Long centerId, String code);

    void delete(VotingTable table);
}
