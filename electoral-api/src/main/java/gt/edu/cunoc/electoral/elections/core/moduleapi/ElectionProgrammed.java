package gt.edu.cunoc.electoral.elections.core.moduleapi;

import gt.edu.cunoc.electoral.shared.messaging.OutgoingEvent;
import java.time.Instant;
import java.util.List;

// La elección pasó a PROGRAMADA: su estructura de centros y mesas y su papeleta quedan congeladas
// enrollment-service la recibe para abrir el empadronamiento y voting-service, para preparar la papeleta
public record ElectionProgrammed(Long electionId, String code, String name, Instant enrollmentDeadline,
        Instant startsAt, Instant closesAt, List<ApprovedCandidacy> options) implements OutgoingEvent {
    @Override
    public String type() {
        return "EleccionProgramada";
    }
}
