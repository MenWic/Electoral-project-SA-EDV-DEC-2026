package gt.edu.cunoc.electoral.voting.usecases.getmyballot.core;

import gt.edu.cunoc.electoral.voting.core.exception.ElectionNotFoundException;
import gt.edu.cunoc.electoral.voting.core.exception.VoterNotEnrolledException;
import gt.edu.cunoc.electoral.voting.core.port.out.IBallotOptionRepository;
import gt.edu.cunoc.electoral.voting.core.port.out.IElectionCopyRepository;
import gt.edu.cunoc.electoral.voting.core.port.out.IEnrolledVoterRepository;
import gt.edu.cunoc.electoral.voting.domain.BallotOption;
import gt.edu.cunoc.electoral.voting.domain.ElectionCopy;
import gt.edu.cunoc.electoral.voting.domain.EnrolledVoter;
import gt.edu.cunoc.electoral.voting.domain.Position;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "mi papeleta": lo que el ciudadano empadronado puede elegir en su municipio asignado
@Service
public class GetMyBallotUseCase {
    private final IElectionCopyRepository elections;
    private final IEnrolledVoterRepository voters;
    private final IBallotOptionRepository options;

    public GetMyBallotUseCase(IElectionCopyRepository elections, IEnrolledVoterRepository voters,
            IBallotOptionRepository options) {
        this.elections = elections;
        this.voters = voters;
        this.options = options;
    }

    @Transactional(readOnly = true)
    public MyBallotResult execute(GetMyBallotQuery query) {
        ElectionCopy election = elections.findByCode(query.electionCode())
                .orElseThrow(ElectionNotFoundException::new);
        EnrolledVoter voter = voters.findVoter(election.getElectionId(), query.citizenAccountId())
                .orElseThrow(VoterNotEnrolledException::new);
        List<BallotOption> ballot = options.ballotOf(election.getElectionId(), voter.municipalityCode().value());
        return new MyBallotResult(election.getCode(), voter.municipalityCode().value(),
                optionsFor(ballot, Position.PRESIDENCIA), optionsFor(ballot, Position.ALCALDIA));
    }

    private static List<MyBallotResult.Option> optionsFor(List<BallotOption> ballot, Position position) {
        return ballot.stream()
                .filter(option -> option.position() == position)
                .map(option -> new MyBallotResult.Option(option.id(), option.candidateNames(), option.partyName(),
                        option.partyAcronym()))
                .toList();
    }
}
