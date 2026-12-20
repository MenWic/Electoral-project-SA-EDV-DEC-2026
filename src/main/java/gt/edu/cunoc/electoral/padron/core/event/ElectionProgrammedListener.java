package gt.edu.cunoc.electoral.padron.core.event;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionProgrammed;
import gt.edu.cunoc.electoral.padron.core.SeatCopier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

// Reacción de padron al programar: copia las mesas congeladas en su propia transacción, después del commit.
@Component
class ElectionProgrammedListener {
    private final SeatCopier seatCopier;

    ElectionProgrammedListener(SeatCopier seatCopier) {
        this.seatCopier = seatCopier;
    }

    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    void on(ElectionProgrammed event) {
        seatCopier.ensureCopied(event.electionId());
    }
}
