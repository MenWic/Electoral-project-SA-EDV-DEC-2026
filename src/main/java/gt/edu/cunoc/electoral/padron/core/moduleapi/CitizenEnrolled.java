package gt.edu.cunoc.electoral.padron.core.moduleapi;

// El ciudadano quedó empadronado con su mesa. notifications envía el correo después del commit.
// No lleva información sobre preferencias de voto.
public record CitizenEnrolled(Long electionId, Long citizenAccountId, String centerName, String centerAddress,
        String tableCode, String municipalityCode) {
}
