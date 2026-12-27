package gt.edu.cunoc.electoral.voting.usecases.getmyballot.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionSummary;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionLookup;
import gt.edu.cunoc.electoral.voting.core.BallotCopier;
import gt.edu.cunoc.electoral.voting.core.exception.VoterNotEnrolledException;
import gt.edu.cunoc.electoral.voting.core.port.out.IBallotOptionRepository;
import gt.edu.cunoc.electoral.voting.core.port.out.IEnrolledVoterRepository;
import gt.edu.cunoc.electoral.voting.domain.BallotOption;
import gt.edu.cunoc.electoral.voting.domain.EnrolledVoter;
import gt.edu.cunoc.electoral.voting.domain.Position;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "mi papeleta": lo que el ciudadano empadronado puede elegir en su municipio asignado
@Service
public class GetMyBallotUseCase {
    private final IElectionLookup elections;
    private final IEnrolledVoterRepository voters;
    private final BallotCopier ballotCopier;
    private final IBallotOptionRepository options;

    public GetMyBallotUseCase(IElectionLookup elections, IEnrolledVoterRepository voters, BallotCopier ballotCopier,
            IBallotOptionRepository options) {
        this.elections = elections;
        this.voters = voters;
        this.ballotCopier = ballotCopier;
        this.options = options;
    }

    // Escribe solo si la copia de la papeleta se perdió al programar
    @Transactional
    public MyBallotResult execute(GetMyBallotQuery query) {
        ElectionSummary election = elections.getByCode(query.electionCode());
        EnrolledVoter voter = voters.findVoter(election.id(), query.citizenAccountId())
                .orElseThrow(VoterNotEnrolledException::new);
        ballotCopier.ensureCopied(election.id());
        List<BallotOption> ballot = options.ballotOf(election.id(), voter.municipalityCode());
        return new MyBallotResult(election.code(), voter.municipalityCode(), optionsFor(ballot, Position.PRESIDENCIA),
                optionsFor(ballot, Position.ALCALDIA));
    }

    private static List<MyBallotResult.Option> optionsFor(List<BallotOption> ballot, Position position) {
        return ballot.stream()
                .filter(option -> option.position() == position)
                .map(option -> new MyBallotResult.Option(option.id(), option.candidateNames(), option.partyName(),
                        option.partyAcronym()))
                .toList();
    }
}
