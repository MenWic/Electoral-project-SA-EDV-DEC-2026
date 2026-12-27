package gt.edu.cunoc.electoral.padron.core.moduleapi;

import gt.edu.cunoc.electoral.shared.messaging.OutgoingEvent;

// El ciudadano quedó empadronado con su mesa; notifications-service le envía el correo
// No lleva el CUI ni información sobre preferencias de voto
public record CitizenEnrolled(Long electionId, Long citizenAccountId, String centerName, String centerAddress,
        String tableCode, String municipalityCode) implements OutgoingEvent {
    @Override
    public String type() {
        return "EmpadronamientoConfirmado";
    }
}
