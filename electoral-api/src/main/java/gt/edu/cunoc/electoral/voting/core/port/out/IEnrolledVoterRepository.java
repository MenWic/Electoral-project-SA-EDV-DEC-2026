package gt.edu.cunoc.electoral.voting.core.port.out;

import gt.edu.cunoc.electoral.voting.domain.EnrolledVoter;
import java.util.Optional;

public interface IEnrolledVoterRepository {

    void saveIfAbsent(EnrolledVoter voter);

    Optional<EnrolledVoter> findVoter(Long electionId, Long citizenAccountId);
}
