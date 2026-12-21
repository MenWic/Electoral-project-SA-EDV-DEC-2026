package gt.edu.cunoc.electoral.voting.domain;

import gt.edu.cunoc.electoral.shared.errors.BusinessRuleException;

// La papeleta no cumple las reglas: falta o se repite un cargo, o la opción no es de la papeleta del votante
public class InvalidBallotException extends BusinessRuleException {
    public InvalidBallotException(String reason) {
        super(reason);
    }
}
