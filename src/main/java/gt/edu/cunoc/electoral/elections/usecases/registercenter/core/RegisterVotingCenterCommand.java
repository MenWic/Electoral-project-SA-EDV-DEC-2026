package gt.edu.cunoc.electoral.elections.usecases.registercenter.core;

public record RegisterVotingCenterCommand(String electionCode, String code, String name, String address,
        String departmentCode, String municipalityCode) {
}
