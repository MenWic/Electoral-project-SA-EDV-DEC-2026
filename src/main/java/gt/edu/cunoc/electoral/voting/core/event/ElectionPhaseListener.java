package gt.edu.cunoc.electoral.voting.core.event;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionClosed;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionProgrammed;
import gt.edu.cunoc.electoral.voting.core.BallotCopier;
import gt.edu.cunoc.electoral.voting.core.BallotShuffler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

// Reacciones de voting a la elección, cada una en su propia transacción después del commit:
// al programar copia la papeleta y al cerrar reordena las papeletas emitidas
@Component
class ElectionPhaseListener {
    private final BallotCopier ballotCopier;
    private final BallotShuffler ballotShuffler;

    ElectionPhaseListener(BallotCopier ballotCopier, BallotShuffler ballotShuffler) {
        this.ballotCopier = ballotCopier;
        this.ballotShuffler = ballotShuffler;
    }

    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    void on(ElectionProgrammed event) {
        ballotCopier.ensureCopied(event.electionId());
    }

    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    void on(ElectionClosed event) {
        ballotShuffler.ensureShuffled(event.electionId());
    }
}
