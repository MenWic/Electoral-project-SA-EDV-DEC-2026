package gt.edu.cunoc.electoral.voting.core.port.out;

import gt.edu.cunoc.electoral.voting.domain.Participation;

public interface IParticipationRepository {

    boolean exists(Long electionId, Long citizenAccountId);

    // Lanza AlreadyVotedException si otra solicitud del mismo ciudadano confirmó primero
    void save(Participation participation);
}
