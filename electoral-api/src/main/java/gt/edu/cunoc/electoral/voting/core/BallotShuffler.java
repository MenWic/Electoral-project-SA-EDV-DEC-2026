package gt.edu.cunoc.electoral.voting.core;

import gt.edu.cunoc.electoral.voting.core.port.out.ICastBallotRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

// Al cerrar, reescribe las papeletas en orden aleatorio: así dejan de compartir id de transacción (xmin)
// y orden físico con su participación. Idempotente: la usan la reacción al cierre y los conteos
@Component
@Slf4j
public class BallotShuffler {
    private final ICastBallotRepository ballots;

    BallotShuffler(ICastBallotRepository ballots) {
        this.ballots = ballots;
    }

    public void ensureShuffled(Long electionId) {
        if (ballots.shuffleOnce(electionId)) {
            log.info("Papeletas de la elección {} reordenadas al azar tras el cierre", electionId);
        }
    }
}
