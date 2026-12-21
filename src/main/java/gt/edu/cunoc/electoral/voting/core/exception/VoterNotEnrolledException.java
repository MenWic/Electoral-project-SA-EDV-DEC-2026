package gt.edu.cunoc.electoral.voting.core.exception;

import gt.edu.cunoc.electoral.shared.errors.BusinessRuleException;

public class VoterNotEnrolledException extends BusinessRuleException {
    public VoterNotEnrolledException() {
        super("El ciudadano no está empadronado en esta elección.");
    }
}
