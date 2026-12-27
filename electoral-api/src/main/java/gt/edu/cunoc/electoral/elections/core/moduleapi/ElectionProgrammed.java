package gt.edu.cunoc.electoral.elections.core.moduleapi;

import gt.edu.cunoc.electoral.shared.messaging.OutgoingEvent;
import java.time.Instant;

// La elección pasó a PROGRAMADA: su estructura de centros y mesas y su papeleta quedan congeladas
// voting reacciona después del commit y enrollment-service la recibe por RabbitMQ para abrir el empadronamiento
public record ElectionProgrammed(Long electionId, String code, Instant enrollmentDeadline, Instant startsAt)
        implements OutgoingEvent {
    @Override
    public String type() {
        return "EleccionProgramada";
    }
}
