package gt.edu.cunoc.electoral.padron.domain;

import gt.edu.cunoc.electoral.shared.errors.OperationPendingException;
import java.util.UUID;

// La recuperación ya tomó la ejecución: quien la llevaba no puede continuarla
public class EnrollmentRequestExpiredException extends OperationPendingException {
    public EnrollmentRequestExpiredException(UUID requestId) {
        super(requestId, "La solicitud no terminó a tiempo. Consulte su estado antes de intentarlo de nuevo.");
    }
}
