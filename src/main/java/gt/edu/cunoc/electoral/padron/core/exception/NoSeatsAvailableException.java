package gt.edu.cunoc.electoral.padron.core.exception;

import gt.edu.cunoc.electoral.shared.errors.BusinessRuleException;

public class NoSeatsAvailableException extends BusinessRuleException {
    public NoSeatsAvailableException() {
        super("No quedan lugares disponibles en las mesas del municipio de residencia del ciudadano.");
    }
}
