package gt.edu.cunoc.electoral.elections.usecases.registervotingcenter.core;

public record RegisterVotingCenterCommand(String electionCode, String code, String name, String address,
        String departmentCode, String municipalityCode) {
}
