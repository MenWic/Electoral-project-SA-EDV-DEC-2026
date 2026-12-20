package gt.edu.cunoc.electoral.elections.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionNotFoundException;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionOperation;
import gt.edu.cunoc.electoral.elections.core.port.out.IElectionRepository;
import gt.edu.cunoc.electoral.elections.domain.Election;
import java.time.Clock;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

// Centros y mesas solo cambian en CONFIGURACION. FOR UPDATE serializa el cambio con programar la elección
// y con quien registra una alcaldía en el mismo municipio.
@Component
public class StructureChangeGuard {
    private final IElectionRepository elections;
    private final Clock clock;

    StructureChangeGuard(IElectionRepository elections, Clock clock) {
        this.elections = elections;
        this.clock = clock;
    }

    // Sin bloqueo, antes de llamar a RENAP: falla rápido si la elección no existe o ya no se configura
    @Transactional(readOnly = true)
    public void check(String electionCode) {
        Election election = elections.findByCode(electionCode).orElseThrow(ElectionNotFoundException::new);
        ElectionOperationPolicy.ensureAllowed(election, ElectionOperation.MANAGE_STRUCTURE, clock.instant());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Election lockForStructureChange(String electionCode) {
        Election election = elections.findByCodeForUpdate(electionCode).orElseThrow(ElectionNotFoundException::new);
        ElectionOperationPolicy.ensureAllowed(election, ElectionOperation.MANAGE_STRUCTURE, clock.instant());
        return election;
    }
}
