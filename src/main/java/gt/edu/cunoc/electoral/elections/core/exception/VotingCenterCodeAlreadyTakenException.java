package gt.edu.cunoc.electoral.elections.core.exception;

import gt.edu.cunoc.electoral.shared.errors.ConflictException;

public class VotingCenterCodeAlreadyTakenException extends ConflictException {
    public VotingCenterCodeAlreadyTakenException(String code) {
        super("Ya existe un centro con el código " + code + " en esta elección.");
    }
}
