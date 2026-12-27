package gt.edu.cunoc.electoral.padron.core.exception;

import gt.edu.cunoc.electoral.shared.errors.ConflictException;

public class EnrollmentInProgressException extends ConflictException {
    public EnrollmentInProgressException() {
        super("Ya hay una solicitud de empadronamiento en curso o confirmada. Consulte su estado.");
    }
}
