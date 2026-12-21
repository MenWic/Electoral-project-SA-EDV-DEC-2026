package gt.edu.cunoc.electoral.elections.core.exception;

import gt.edu.cunoc.electoral.shared.errors.NotFoundException;

public class VotingTableNotFoundException extends NotFoundException {
    public VotingTableNotFoundException() {
        super("La mesa no existe en este centro.");
    }
}
