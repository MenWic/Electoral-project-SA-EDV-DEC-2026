package gt.edu.cunoc.electoral.padron.domain;

import gt.edu.cunoc.electoral.shared.errors.BusinessRuleException;

public class CitizenNotEnabledException extends BusinessRuleException {
    public CitizenNotEnabledException() {
        super("El ciudadano no está habilitado en RENAP para empadronarse.");
    }
}
