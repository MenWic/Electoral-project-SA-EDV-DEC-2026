package gt.edu.cunoc.electoral.voting.core.exception;

import gt.edu.cunoc.electoral.shared.errors.ConflictException;

public class AlreadyVotedException extends ConflictException {
    public AlreadyVotedException() {
        super("El ciudadano ya votó en esta elección.");
    }
}
