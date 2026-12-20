package gt.edu.cunoc.electoral.identity.core.exception;

import gt.edu.cunoc.electoral.shared.errors.BusinessRuleException;

// El ciudadano no está habilitado.
public class CitizenNotEnabledException extends BusinessRuleException {
    public CitizenNotEnabledException() {
        super("El ciudadano no está habilitado.");
    }
}
