package gt.edu.cunoc.electoral.padron.core.exception;

import gt.edu.cunoc.electoral.shared.errors.BusinessRuleException;

public class CitizenNotInRegistryException extends BusinessRuleException {
    public CitizenNotInRegistryException() {
        super("El CUI no existe en RENAP.");
    }
}
