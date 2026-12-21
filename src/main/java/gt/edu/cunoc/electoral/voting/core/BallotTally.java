package gt.edu.cunoc.electoral.voting.core;

import gt.edu.cunoc.electoral.voting.core.moduleapi.IBallotTally;
import gt.edu.cunoc.electoral.voting.core.moduleapi.MunicipalityBallots;
import gt.edu.cunoc.electoral.voting.core.moduleapi.TallyCount;
import gt.edu.cunoc.electoral.voting.core.moduleapi.TallyOption;
import gt.edu.cunoc.electoral.voting.core.port.out.IBallotOptionRepository;
import gt.edu.cunoc.electoral.voting.core.port.out.ICastBallotRepository;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// Agregados para results. Antes de entregar conteos reordena las papeletas si la reacción al cierre se perdió
@Component
class BallotTally implements IBallotTally {
    private final BallotShuffler shuffler;
    private final ICastBallotRepository ballots;
    private final IBallotOptionRepository options;

    BallotTally(BallotShuffler shuffler, ICastBallotRepository ballots, IBallotOptionRepository options) {
        this.shuffler = shuffler;
        this.ballots = ballots;
        this.options = options;
    }

    @Override
    @Transactional
    public List<TallyCount> countsOf(Long electionId) {
        shuffler.ensureShuffled(electionId);
        return ballots.countsOf(electionId);
    }

    @Override
    public List<TallyOption> optionsOf(Long electionId) {
        return options.allOf(electionId).stream()
                .map(option -> new TallyOption(option.candidacyId(), option.position().name(),
                        option.municipalityCode(), option.candidateNames(), option.partyName(), option.partyAcronym()))
                .toList();
    }

    @Override
    public List<MunicipalityBallots> ballotsByMunicipality(Long electionId) {
        return ballots.ballotsByMunicipality(electionId);
    }
}
