package gt.edu.cunoc.electoral.voting.core;

import gt.edu.cunoc.electoral.voting.core.moduleapi.IBallotTally;
import gt.edu.cunoc.electoral.voting.core.moduleapi.TallyCount;
import gt.edu.cunoc.electoral.voting.core.port.out.ICastBallotRepository;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// Conteos para results. Antes de entregarlos reordena las papeletas si la reacción al cierre se perdió
@Component
class BallotTally implements IBallotTally {
    private final BallotShuffler shuffler;
    private final ICastBallotRepository ballots;

    BallotTally(BallotShuffler shuffler, ICastBallotRepository ballots) {
        this.shuffler = shuffler;
        this.ballots = ballots;
    }

    @Override
    @Transactional
    public List<TallyCount> countsOf(Long electionId) {
        shuffler.ensureShuffled(electionId);
        return ballots.countsOf(electionId);
    }
}
