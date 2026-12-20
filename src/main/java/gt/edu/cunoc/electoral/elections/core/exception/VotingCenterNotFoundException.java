package gt.edu.cunoc.electoral.elections.core.exception;

import gt.edu.cunoc.electoral.shared.errors.NotFoundException;

public class VotingCenterNotFoundException extends NotFoundException {
    public VotingCenterNotFoundException() {
        super("El centro de votación no existe en esta elección.");
    }
}
