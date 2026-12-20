package gt.edu.cunoc.electoral.elections.core.port.out;

import gt.edu.cunoc.electoral.elections.domain.VotingCenter;
import java.util.Optional;

public interface IVotingCenterRepository {

    VotingCenter save(VotingCenter center);

    Optional<VotingCenter> findByCode(Long electionId, String code);

    void delete(VotingCenter center);
}
