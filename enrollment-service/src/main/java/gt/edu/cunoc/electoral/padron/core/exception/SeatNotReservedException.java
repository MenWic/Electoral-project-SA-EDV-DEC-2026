package gt.edu.cunoc.electoral.padron.core.exception;

import gt.edu.cunoc.electoral.shared.errors.ExternalServiceException;

// La reserva no se hizo y es seguro que no quedó ningún lugar ocupado
public class SeatNotReservedException extends ExternalServiceException {
    public SeatNotReservedException() {
        super("La asignación de mesas no está disponible. Intente de nuevo en unos minutos.");
    }
}
