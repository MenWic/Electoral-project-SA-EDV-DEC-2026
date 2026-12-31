package gt.edu.cunoc.electoral.notifications.core.event;

// EmpadronamientoConfirmado: centro y mesa asignados, con los campos que usa el correo
public record CitizenEnrolled(Long electionId, Long citizenAccountId, String centerName, String centerAddress,
        String tableCode) { }
