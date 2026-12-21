package gt.edu.cunoc.electoral.elections.core.exception;

import gt.edu.cunoc.electoral.shared.errors.ConflictException;

public class UnpublishedElectionExistsException extends ConflictException {
    public UnpublishedElectionExistsException() {
        super("Ya existe una elección que no ha sido publicada; solo puede haber una a la vez.");
    }
}
