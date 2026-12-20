package gt.edu.cunoc.electoral.partidos.domain;

import gt.edu.cunoc.electoral.shared.errors.ConflictException;

// La transición no está permitida en el estado actual.
public class InvalidReviewException extends ConflictException {
    public InvalidReviewException() {
        super("La transición no está permitida en el estado actual.");
    }
}
