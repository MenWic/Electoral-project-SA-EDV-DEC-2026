package gt.edu.cunoc.electoral.elections.core.exception;

import gt.edu.cunoc.electoral.shared.errors.ConflictException;

public class ElectionCodeAlreadyTakenException extends ConflictException {
    public ElectionCodeAlreadyTakenException(String code) {
        super("Ya existe una elección con el código " + code + ".");
    }
}
