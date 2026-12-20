package gt.edu.cunoc.electoral.voting.core.port.out;

import gt.edu.cunoc.electoral.voting.domain.BallotOption;
import java.util.List;

public interface IBallotOptionRepository {

    boolean existsFor(Long electionId);

    void insertMissing(List<BallotOption> options);

    // Presidenciales de la elección y alcaldías del municipio del votante
    List<BallotOption> ballotOf(Long electionId, String municipalityCode);

    List<BallotOption> allOf(Long electionId);
}
