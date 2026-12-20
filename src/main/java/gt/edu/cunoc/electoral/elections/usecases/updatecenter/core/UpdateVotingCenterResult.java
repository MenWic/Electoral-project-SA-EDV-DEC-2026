package gt.edu.cunoc.electoral.elections.usecases.updatecenter.core;

public record UpdateVotingCenterResult(String code, String name, String address, String departmentCode,
        String municipalityCode) {
}
