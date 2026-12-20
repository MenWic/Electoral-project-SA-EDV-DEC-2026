package gt.edu.cunoc.electoral.voting.usecases.castvote.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionOperation;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionSummary;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionGuard;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionLookup;
import gt.edu.cunoc.electoral.padron.core.moduleapi.IEnrollmentLookup;
import gt.edu.cunoc.electoral.padron.core.moduleapi.VoterPlacement;
import gt.edu.cunoc.electoral.voting.core.BallotCopier;
import gt.edu.cunoc.electoral.voting.core.exception.AlreadyVotedException;
import gt.edu.cunoc.electoral.voting.core.exception.VoterNotEnrolledException;
import gt.edu.cunoc.electoral.voting.core.port.out.IBallotOptionRepository;
import gt.edu.cunoc.electoral.voting.core.port.out.ICastBallotRepository;
import gt.edu.cunoc.electoral.voting.core.port.out.IParticipationRepository;
import gt.edu.cunoc.electoral.voting.domain.CastBallot;
import gt.edu.cunoc.electoral.voting.domain.Participation;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "votar": participación y papeleta se confirman juntas o ninguna
// FOR SHARE sobre la elección hace que el cierre espere a este voto. No publica eventos ni registra quién
// votó ni qué eligió (secreto del voto)
@Service
@Slf4j
public class CastVoteUseCase {
    private final IElectionLookup elections;
    private final IElectionGuard guard;
    private final IEnrollmentLookup enrollments;
    private final BallotCopier ballotCopier;
    private final IBallotOptionRepository options;
    private final IParticipationRepository participations;
    private final ICastBallotRepository ballots;

    public CastVoteUseCase(IElectionLookup elections, IElectionGuard guard, IEnrollmentLookup enrollments,
            BallotCopier ballotCopier, IBallotOptionRepository options, IParticipationRepository participations,
            ICastBallotRepository ballots) {
        this.elections = elections;
        this.guard = guard;
        this.enrollments = enrollments;
        this.ballotCopier = ballotCopier;
        this.options = options;
        this.participations = participations;
        this.ballots = ballots;
    }

    @Transactional
    public void execute(CastVoteCommand command) {
        ElectionSummary election = elections.getByCode(command.electionCode());
        guard.lockAndCheck(election.id(), ElectionOperation.CAST_VOTE);
        VoterPlacement voter = enrollments.findVoter(election.id(), command.citizenAccountId())
                .orElseThrow(VoterNotEnrolledException::new);
        // Antes de validar las selecciones: un reintento recibe 409 aunque cambie su papeleta
        if (participations.exists(election.id(), command.citizenAccountId())) {
            throw new AlreadyVotedException();
        }
        ballotCopier.ensureCopied(election.id());
        CastBallot ballot = CastBallot.cast(UUID.randomUUID(), election.id(), voter.municipalityCode(),
                options.ballotOf(election.id(), voter.municipalityCode()), command.selections());

        participations.save(new Participation(election.id(), command.citizenAccountId(), voter.tableId()));
        ballots.save(ballot);
        log.info("Papeleta aceptada en la elección {}", election.code());
    }
}
