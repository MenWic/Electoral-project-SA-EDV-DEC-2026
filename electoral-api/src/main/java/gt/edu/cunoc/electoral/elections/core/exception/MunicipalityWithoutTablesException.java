package gt.edu.cunoc.electoral.elections.core.exception;

import gt.edu.cunoc.electoral.shared.errors.BusinessRuleException;

public class MunicipalityWithoutTablesException extends BusinessRuleException {
    public MunicipalityWithoutTablesException() {
        super("El municipio de residencia del ciudadano no tiene mesas en esta elección.");
    }
}
