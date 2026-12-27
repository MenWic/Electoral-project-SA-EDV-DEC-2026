package gt.edu.cunoc.electoral.elections.core.port.out;

import gt.edu.cunoc.electoral.elections.domain.VotingCenter;
import java.util.Optional;

// Centros de votación de una elección
public interface IVotingCenterRepository {

    VotingCenter save(VotingCenter center);

    Optional<VotingCenter> findByCode(Long electionId, String code);

    long countInMunicipality(Long electionId, String municipalityCode);

    void delete(VotingCenter center);
}
