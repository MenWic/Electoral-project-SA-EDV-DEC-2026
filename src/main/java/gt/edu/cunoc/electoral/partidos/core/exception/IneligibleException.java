package gt.edu.cunoc.electoral.partidos.core.exception;

import gt.edu.cunoc.electoral.shared.errors.BusinessRuleException;

// Explica la regla incumplida sin divulgar datos personales.
public class IneligibleException extends BusinessRuleException {
    public IneligibleException(String message) {
        super(message);
    }
}
