package gt.edu.cunoc.electoral.elections.domain;

import gt.edu.cunoc.electoral.shared.errors.ConflictException;

public class ElectionNotEditableException extends ConflictException {
    public ElectionNotEditableException(ElectionStatus status) {
        super("La elección solo puede modificarse en CONFIGURACION; su estado es " + status + ".");
    }
}
