package gt.edu.cunoc.electoral.padron.domain;

import gt.edu.cunoc.electoral.shared.errors.ConflictException;

public class EnrollmentClosedException extends ConflictException {
    public EnrollmentClosedException() {
        super("El periodo de empadronamiento de esta elección ya terminó.");
    }
}
