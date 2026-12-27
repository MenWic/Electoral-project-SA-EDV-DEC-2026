package gt.edu.cunoc.electoral.padron.core.exception;

import gt.edu.cunoc.electoral.shared.errors.ExternalServiceException;

public class SeatNotReleasedException extends ExternalServiceException {
    public SeatNotReleasedException() {
        super("El lugar reservado todavía no se pudo liberar.");
    }
}
