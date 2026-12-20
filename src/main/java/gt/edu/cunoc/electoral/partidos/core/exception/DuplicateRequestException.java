package gt.edu.cunoc.electoral.partidos.core.exception;

import gt.edu.cunoc.electoral.shared.errors.ConflictException;

// Explica la regla incumplida sin divulgar datos personales.
public class DuplicateRequestException extends ConflictException {
    public DuplicateRequestException(String message) {
        super(message);
    }
}
