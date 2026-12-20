package gt.edu.cunoc.electoral.partidos.core.exception;

import gt.edu.cunoc.electoral.shared.errors.BusinessRuleException;

// Indique el motivo de la observación o el rechazo.
public class ReasonRequiredException extends BusinessRuleException {
    public ReasonRequiredException() {
        super("Indique el motivo de la observación o el rechazo.");
    }
}
