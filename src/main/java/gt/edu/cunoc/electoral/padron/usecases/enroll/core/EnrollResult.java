package gt.edu.cunoc.electoral.padron.usecases.enroll.core;

public record EnrollResult(String electionCode, String municipalityCode, String centerCode, String centerName,
        String centerAddress, String tableCode) {
}
