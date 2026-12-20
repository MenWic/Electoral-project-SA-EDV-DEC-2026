package gt.edu.cunoc.electoral.elections.core.exception;

import gt.edu.cunoc.electoral.shared.errors.BusinessRuleException;

public class UnknownTerritoryException extends BusinessRuleException {
    public UnknownTerritoryException() {
        super("El municipio no existe en RENAP o no pertenece al departamento indicado.");
    }
}
