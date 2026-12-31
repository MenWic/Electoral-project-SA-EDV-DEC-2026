package gt.edu.cunoc.electoral.voting.domain;

import gt.edu.cunoc.electoral.shared.errors.ConflictException;

// La fase o el plazo de la elección no permite la operación
public class ElectionOperationNotAllowedException extends ConflictException {
    public ElectionOperationNotAllowedException(String reason) {
        super(reason);
    }
}
