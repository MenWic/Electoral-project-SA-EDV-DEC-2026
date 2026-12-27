package gt.edu.cunoc.electoral.padron.core.port.out;

import gt.edu.cunoc.electoral.padron.domain.EnrollmentSaga;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

// Avance de cada solicitud de empadronamiento, guardado paso a paso para poder retomarla o deshacerla
public interface IEnrollmentSagaRepository {

    // Una sola ejecución viva por ciudadano y elección: la segunda recibe EnrollmentInProgressException
    void save(EnrollmentSaga saga);

    // Bloquea la fila hasta el commit: la solicitud y la recuperación no avanzan la misma ejecución a la vez
    Optional<EnrollmentSaga> findByIdForUpdate(UUID id);

    // Vencidas sin terminar y compensaciones pendientes, las más antiguas primero
    List<UUID> findUnfinished(Instant now, int limit);
}
