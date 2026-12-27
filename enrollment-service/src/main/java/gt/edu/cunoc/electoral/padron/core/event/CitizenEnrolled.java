package gt.edu.cunoc.electoral.padron.core.event;

import gt.edu.cunoc.electoral.shared.messaging.OutgoingEvent;

// El ciudadano quedó empadronado con su mesa: voting lo admite a votar y notifications le avisa
// No lleva el CUI ni información sobre preferencias de voto
public record CitizenEnrolled(Long electionId, Long citizenAccountId, Long tableId, String centerName,
        String centerAddress, String tableCode, String municipalityCode) implements OutgoingEvent {
    @Override
    public String type() {
        return "EmpadronamientoConfirmado";
    }
}
