package gt.edu.cunoc.electoral.elections.usecases.updatevotingcenter.core;

public record UpdateVotingCenterCommand(String electionCode, String centerCode, String name, String address,
        String departmentCode, String municipalityCode) {
}
