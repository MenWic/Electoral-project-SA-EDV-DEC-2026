package gt.edu.cunoc.electoral.identity.core.exception;

import gt.edu.cunoc.electoral.shared.errors.BusinessRuleException;

// El ciudadano no figura en el registro.
public class CitizenNotInRegistryException extends BusinessRuleException {
    public CitizenNotInRegistryException() {
        super("El ciudadano no figura en el registro.");
    }
}
