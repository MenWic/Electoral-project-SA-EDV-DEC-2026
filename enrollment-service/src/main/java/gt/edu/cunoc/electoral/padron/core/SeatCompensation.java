package gt.edu.cunoc.electoral.padron.core;

import gt.edu.cunoc.electoral.padron.core.exception.SeatNotReleasedException;
import gt.edu.cunoc.electoral.padron.core.port.out.ISeatReservations;
import java.time.Clock;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

// Compensación de la SAGA: libera el lugar y solo entonces la da por COMPENSADA. Se puede repetir sin efecto doble
@Component
@Slf4j
public class SeatCompensation {
    private final ISeatReservations seats;
    private final SagaProgress progress;
    private final Clock clock;

    public SeatCompensation(ISeatReservations seats, SagaProgress progress, Clock clock) {
        this.seats = seats;
        this.progress = progress;
        this.clock = clock;
    }

    // false: electoral-api no respondió y la recuperación lo intentará de nuevo
    public boolean releaseSeatOf(UUID sagaId) {
        try {
            seats.release(sagaId);
        } catch (SeatNotReleasedException unavailable) {
            log.warn("SAGA {} sigue COMPENSANDO: el lugar no se pudo liberar todavía", sagaId);
            return false;
        }
        progress.record(sagaId, saga -> saga.compensate(clock.instant()));
        log.info("SAGA {} COMPENSADA: lugar liberado", sagaId);
        return true;
    }
}
