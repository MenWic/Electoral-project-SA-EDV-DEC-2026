package gt.edu.cunoc.electoral.padron.usecases.enrollcitizen.core;

public record EnrollCitizenResult(String electionCode, String municipalityCode, String centerCode, String centerName,
        String centerAddress, String tableCode) {
}
