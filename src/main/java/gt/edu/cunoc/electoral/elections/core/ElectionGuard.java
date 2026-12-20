package gt.edu.cunoc.electoral.elections.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionNotFoundException;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionOperation;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionGuard;
import gt.edu.cunoc.electoral.elections.core.port.out.IElectionRepository;
import java.time.Clock;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

// Implementa el guardián que usan los demás módulos antes de escribir.
@Component
class ElectionGuard implements IElectionGuard {
    private final IElectionRepository elections;
    private final Clock clock;

    ElectionGuard(IElectionRepository elections, Clock clock) {
        this.elections = elections;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public void check(Long electionId, ElectionOperation operation) {
        var election = elections.findById(electionId).orElseThrow(ElectionNotFoundException::new);
        ElectionOperationPolicy.ensureAllowed(election, operation, clock.instant());
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void lockAndCheck(Long electionId, ElectionOperation operation) {
        var election = elections.findByIdForShare(electionId).orElseThrow(ElectionNotFoundException::new);
        ElectionOperationPolicy.ensureAllowed(election, operation, clock.instant());
    }
}
