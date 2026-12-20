package gt.edu.cunoc.electoral.padron.usecases.enrollcitizen.core;

// El ciudadano sale siempre del token, nunca del cuerpo
public record EnrollCitizenCommand(String electionCode, Long citizenAccountId, String citizenCui) {
}
