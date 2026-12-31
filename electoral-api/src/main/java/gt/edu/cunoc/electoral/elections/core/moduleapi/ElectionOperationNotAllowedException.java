package gt.edu.cunoc.electoral.elections.core.moduleapi;

import gt.edu.cunoc.electoral.shared.errors.ConflictException;

public class ElectionOperationNotAllowedException extends ConflictException {
    public ElectionOperationNotAllowedException(String reason) {
        super(reason);
    }
}
