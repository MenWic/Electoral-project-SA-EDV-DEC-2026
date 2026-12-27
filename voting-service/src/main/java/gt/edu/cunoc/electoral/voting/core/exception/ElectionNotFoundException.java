package gt.edu.cunoc.electoral.voting.core.exception;

import gt.edu.cunoc.electoral.shared.errors.NotFoundException;

public class ElectionNotFoundException extends NotFoundException {
    public ElectionNotFoundException() {
        super("La elección no existe o todavía no está programada.");
    }
}
