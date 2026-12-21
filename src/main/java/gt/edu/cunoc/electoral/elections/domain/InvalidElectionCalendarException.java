package gt.edu.cunoc.electoral.elections.domain;

import gt.edu.cunoc.electoral.shared.errors.BusinessRuleException;

public class InvalidElectionCalendarException extends BusinessRuleException {
    public InvalidElectionCalendarException() {
        super("Los plazos deben respetar el orden: inscripción de partidos, inscripción de candidaturas, "
                + "empadronamiento (no posterior al inicio), inicio y cierre de la jornada.");
    }
}
