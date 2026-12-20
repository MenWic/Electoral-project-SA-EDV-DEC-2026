package gt.edu.cunoc.electoral.elections.core.moduleapi;

import gt.edu.cunoc.electoral.shared.errors.NotFoundException;

public class ElectionNotFoundException extends NotFoundException {
    public ElectionNotFoundException() {
        super("La elección no existe.");
    }
}
