package gt.edu.cunoc.electoral.elections.core.moduleapi;

import gt.edu.cunoc.electoral.shared.messaging.OutgoingEvent;

// La elección pasó a CERRADA: voting-service deja de recibir papeletas y hace el escrutinio
public record ElectionClosed(Long electionId) implements OutgoingEvent {
    @Override
    public String type() {
        return "EleccionCerrada";
    }
}
