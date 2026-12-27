package gt.edu.cunoc.electoral.padron.core.exception;

import gt.edu.cunoc.electoral.shared.errors.NotFoundException;

public class EnrollmentRequestNotFoundException extends NotFoundException {
    public EnrollmentRequestNotFoundException() {
        super("La solicitud de empadronamiento no existe.");
    }
}
