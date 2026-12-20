package gt.edu.cunoc.electoral.results.core.event;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionClosed;
import gt.edu.cunoc.electoral.results.core.Scrutiny;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

// Reacción de results al cierre: consolida el escrutinio en su propia transacción, después del commit
@Component
class ElectionClosedListener {
    private final Scrutiny scrutiny;

    ElectionClosedListener(Scrutiny scrutiny) {
        this.scrutiny = scrutiny;
    }

    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    void on(ElectionClosed event) {
        scrutiny.ensureConsolidated(event.electionId());
    }
}
