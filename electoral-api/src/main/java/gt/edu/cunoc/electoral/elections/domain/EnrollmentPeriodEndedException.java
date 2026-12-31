package gt.edu.cunoc.electoral.elections.domain;

import gt.edu.cunoc.electoral.shared.errors.ConflictException;
import gt.edu.cunoc.electoral.shared.time.GuatemalaTime;
import java.time.Instant;

// Todavía en CONFIGURACION el calendario se puede corregir: el mensaje dice cómo continuar
public class EnrollmentPeriodEndedException extends ConflictException {
    public EnrollmentPeriodEndedException(Instant enrollmentDeadline) {
        super("La elección no puede programarse: el límite de empadronamiento ya venció ("
                + GuatemalaTime.readable(enrollmentDeadline) + "). Corrija el calendario antes de programarla.");
    }
}
