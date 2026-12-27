package gt.edu.cunoc.electoral.padron.core.port.out;

import gt.edu.cunoc.electoral.padron.domain.AssignedTable;
import java.util.UUID;

// Lugares en mesa, que son de electoral-api. Repetir una llamada con el mismo id no cambia el resultado
// Nunca se llama dentro de una transacción
public interface ISeatReservations {

    // Sin cupo, NoSeatsAvailableException; fuera de plazo, EnrollmentClosedException. Si no hubo respuesta, distingue
    // SeatNotReservedException (no quedó nada) de UncertainSeatReservationException (pudo quedar)
    AssignedTable reserve(UUID sagaId, Long electionId, String municipalityCode);

    // También vale si la reserva nunca llegó. Si no se pudo, SeatNotReleasedException
    void release(UUID sagaId);
}
