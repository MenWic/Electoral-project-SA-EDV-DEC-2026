package gt.edu.cunoc.electoral.padron.core.exception;

import gt.edu.cunoc.electoral.shared.errors.ConflictException;

public class AlreadyEnrolledException extends ConflictException {
    public AlreadyEnrolledException() {
        super("El ciudadano ya está empadronado en esta elección.");
    }
}
