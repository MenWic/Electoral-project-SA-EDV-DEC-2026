package gt.edu.cunoc.electoral.padron.usecases.enroll.core;

// El ciudadano sale siempre del token, nunca del cuerpo.
public record EnrollCitizenCommand(String electionCode, Long citizenAccountId, String citizenCui) {
}
