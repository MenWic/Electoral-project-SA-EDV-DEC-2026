package gt.edu.cunoc.electoral.elections.domain;

import gt.edu.cunoc.electoral.shared.errors.BusinessRuleException;

public class VotingTableFullException extends BusinessRuleException {
    public VotingTableFullException() {
        super("La mesa ya no tiene lugares disponibles.");
    }
}
