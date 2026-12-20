package gt.edu.cunoc.electoral.padron.domain;

import gt.edu.cunoc.electoral.shared.errors.BusinessRuleException;

public class UnderageCitizenException extends BusinessRuleException {
    public UnderageCitizenException() {
        super("El ciudadano debe tener al menos 18 años en la fecha de inicio de la jornada electoral.");
    }
}
