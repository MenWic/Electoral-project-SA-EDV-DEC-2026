package gt.edu.cunoc.electoral.padron.core;

import gt.edu.cunoc.electoral.padron.core.port.out.IEnrollmentSagaRepository;
import gt.edu.cunoc.electoral.padron.domain.EnrollmentSaga;
import java.util.UUID;
import java.util.function.Consumer;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// Anota cada avance de una SAGA con su fila bloqueada. Es una transacción corta propia, o parte de la que ya esté
// abierta cuando el avance debe confirmarse junto con otro cambio
@Component
public class SagaProgress {
    private final IEnrollmentSagaRepository sagas;

    public SagaProgress(IEnrollmentSagaRepository sagas) {
        this.sagas = sagas;
    }

    @Transactional
    public EnrollmentSaga record(UUID sagaId, Consumer<EnrollmentSaga> change) {
        EnrollmentSaga saga = sagas.findByIdForUpdate(sagaId).orElseThrow();
        change.accept(saga);
        sagas.save(saga);
        return saga;
    }
}
