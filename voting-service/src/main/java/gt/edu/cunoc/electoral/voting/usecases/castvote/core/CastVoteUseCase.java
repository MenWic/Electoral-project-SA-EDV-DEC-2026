package gt.edu.cunoc.electoral.voting.usecases.castvote.core;

import gt.edu.cunoc.electoral.voting.core.exception.AlreadyVotedException;
import gt.edu.cunoc.electoral.voting.core.exception.ElectionNotFoundException;
import gt.edu.cunoc.electoral.voting.core.exception.VoterNotEnrolledException;
import gt.edu.cunoc.electoral.voting.core.port.out.IBallotOptionRepository;
import gt.edu.cunoc.electoral.voting.core.port.out.ICastBallotRepository;
import gt.edu.cunoc.electoral.voting.core.port.out.IElectionCopyRepository;
import gt.edu.cunoc.electoral.voting.core.port.out.IEnrolledVoterRepository;
import gt.edu.cunoc.electoral.voting.core.port.out.IParticipationRepository;
import gt.edu.cunoc.electoral.voting.domain.CastBallot;
import gt.edu.cunoc.electoral.voting.domain.ElectionCopy;
import gt.edu.cunoc.electoral.voting.domain.EnrolledVoter;
import gt.edu.cunoc.electoral.voting.domain.Participation;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "votar": participación y papeleta se confirman juntas o ninguna, sin llamar a otro servicio
// FOR SHARE sobre la copia de la elección hace que el cierre espere a este voto. No publica eventos ni deja
// rastro en los logs, tampoco de que se aceptó una papeleta (secreto del voto)
@Service
public class CastVoteUseCase {
    private final IElectionCopyRepository elections;
    private final IEnrolledVoterRepository voters;
    private final IBallotOptionRepository options;
    private final IParticipationRepository participations;
    private final ICastBallotRepository ballots;
    private final Clock clock;

    public CastVoteUseCase(IElectionCopyRepository elections, IEnrolledVoterRepository voters,
            IBallotOptionRepository options, IParticipationRepository participations, ICastBallotRepository ballots,
            Clock clock) {
        this.elections = elections;
        this.voters = voters;
        this.options = options;
        this.participations = participations;
        this.ballots = ballots;
        this.clock = clock;
    }

    @Transactional
    public void execute(CastVoteCommand command) {
        ElectionCopy election = elections.findByCodeForShare(command.electionCode())
                .orElseThrow(ElectionNotFoundException::new);
        election.requireVotingOpen(clock.instant());
        Long electionId = election.getElectionId();
        EnrolledVoter voter = voters.findVoter(electionId, command.citizenAccountId())
                .orElseThrow(VoterNotEnrolledException::new);
        // Antes de validar las selecciones: un reintento recibe 409 aunque cambie su papeleta
        if (participations.exists(electionId, command.citizenAccountId())) {
            throw new AlreadyVotedException();
        }
        CastBallot ballot = CastBallot.cast(UUID.randomUUID(), electionId, voter.municipalityCode(),
                options.ballotOf(electionId, voter.municipalityCode().value()), command.selections());

        participations.save(new Participation(electionId, command.citizenAccountId(), voter.tableId()));
        ballots.save(ballot);
    }
}
