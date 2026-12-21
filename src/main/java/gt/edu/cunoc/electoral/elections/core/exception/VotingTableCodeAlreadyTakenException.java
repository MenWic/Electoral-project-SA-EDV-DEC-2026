package gt.edu.cunoc.electoral.elections.core.exception;

import gt.edu.cunoc.electoral.shared.errors.ConflictException;

public class VotingTableCodeAlreadyTakenException extends ConflictException {
    public VotingTableCodeAlreadyTakenException(String code) {
        super("Ya existe una mesa con el código " + code + " en este centro.");
    }
}
