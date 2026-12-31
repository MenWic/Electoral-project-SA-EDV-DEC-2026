package gt.edu.cunoc.electoral.padron.core.exception;

import gt.edu.cunoc.electoral.shared.errors.ExternalServiceException;

// La petición pudo llegar pero no hubo respuesta clara: el lugar puede estar ocupado y hay que liberarlo
public class UncertainSeatReservationException extends ExternalServiceException {
    public UncertainSeatReservationException() {
        super("La asignación de la mesa no respondió a tiempo.");
    }
}
