package gt.edu.cunoc.electoral.elections.usecases.registercenter.core;

public record RegisterVotingCenterResult(String code, String name, String address, String departmentCode,
        String municipalityCode) {
}
