package gt.edu.cunoc.electoral.padron.core.exception;

import gt.edu.cunoc.electoral.shared.errors.NotFoundException;

public class EnrollmentNotFoundException extends NotFoundException {
    public EnrollmentNotFoundException() {
        super("El ciudadano no está empadronado en esta elección.");
    }
}
