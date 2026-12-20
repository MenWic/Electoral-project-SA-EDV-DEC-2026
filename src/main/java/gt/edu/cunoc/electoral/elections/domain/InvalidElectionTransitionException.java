package gt.edu.cunoc.electoral.elections.domain;

import gt.edu.cunoc.electoral.shared.errors.ConflictException;

// Transición rechazada porque no cumple su condición o no respeta el calendario.
public class InvalidElectionTransitionException extends ConflictException {
    public InvalidElectionTransitionException(String reason) {
        super(reason);
    }
}
