package gt.edu.cunoc.electoral.elections.usecases.opencenter.core;

public record OpenVotingCenterCommand(String electionCode, String code, String name, String address,
        String departmentCode, String municipalityCode) {
}
