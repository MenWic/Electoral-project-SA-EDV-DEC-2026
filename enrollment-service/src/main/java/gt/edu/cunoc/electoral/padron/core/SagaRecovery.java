package gt.edu.cunoc.electoral.padron.core;

import gt.edu.cunoc.electoral.padron.core.port.out.IEnrollmentSagaRepository;
import gt.edu.cunoc.electoral.padron.domain.EnrollmentSaga;
import java.time.Clock;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// Termina las SAGA que nadie está terminando: el servicio cayó a la mitad, la reserva no respondió o no se pudo
// liberar. Solo compensa y nunca continúa, para no competir con una ejecución viva
@Component
@Slf4j
public class SagaRecovery {
    private static final int BATCH_SIZE = 20;

    private final IEnrollmentSagaRepository sagas;
    private final SagaProgress progress;
    private final SeatCompensation compensation;
    private final Clock clock;

    public SagaRecovery(IEnrollmentSagaRepository sagas, SagaProgress progress, SeatCompensation compensation,
            Clock clock) {
        this.sagas = sagas;
        this.progress = progress;
        this.compensation = compensation;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${electoral.enrollment.recovery-interval}")
    public void compensateUnfinished() {
        for (UUID sagaId : sagas.findUnfinished(clock.instant(), BATCH_SIZE)) {
            // Primero COMPENSANDO y después liberar: así la ejecución viva ya no puede registrar el padrón
            EnrollmentSaga saga = progress.record(sagaId, unfinished -> unfinished.expire(clock.instant()));
            // Si una no se puede liberar, las demás siguen y esa se reintenta en la próxima vuelta
            if (saga.isCompensating()) {
                compensation.releaseSeatOf(sagaId);
            }
        }
    }
}
