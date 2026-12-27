package gt.edu.cunoc.electoral.elections.core.moduleapi;

import gt.edu.cunoc.electoral.shared.messaging.OutgoingEvent;

// La elección pasó a ABIERTA: voting-service empieza a recibir papeletas
public record ElectionOpened(Long electionId) implements OutgoingEvent {
    @Override
    public String type() {
        return "EleccionAbierta";
    }
}
