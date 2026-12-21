package gt.edu.cunoc.electoral.voting.core.port.out;

import gt.edu.cunoc.electoral.voting.core.moduleapi.MunicipalityBallots;
import gt.edu.cunoc.electoral.voting.core.moduleapi.TallyCount;
import gt.edu.cunoc.electoral.voting.domain.CastBallot;
import java.util.List;

public interface ICastBallotRepository {

    void save(CastBallot ballot);

    // Marca la elección y reescribe sus papeletas en orden aleatorio; false si ya estaba marcada
    boolean shuffleOnce(Long electionId);

    List<TallyCount> countsOf(Long electionId);

    List<MunicipalityBallots> ballotsByMunicipality(Long electionId);
}
