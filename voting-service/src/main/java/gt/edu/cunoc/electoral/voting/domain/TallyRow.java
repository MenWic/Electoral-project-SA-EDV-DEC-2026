package gt.edu.cunoc.electoral.voting.domain;

import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;

// Votos de una opción (o en blanco, sin candidatura) para un cargo en un municipio
public record TallyRow(MunicipalityCode municipalityCode, Position position, Long candidacyId, String candidateNames,
        String partyName, String partyAcronym, long votes) {

    public static TallyRow of(MunicipalityCode municipalityCode, BallotOption option, long votes) {
        return new TallyRow(municipalityCode, option.position(), option.candidacyId(), option.candidateNames(),
                option.partyName(), option.partyAcronym(), votes);
    }

    public static TallyRow blank(MunicipalityCode municipalityCode, Position position, long votes) {
        return new TallyRow(municipalityCode, position, null, null, null, null, votes);
    }

    public boolean isBlank() {
        return candidacyId == null;
    }

    public String departmentCode() {
        return municipalityCode.departmentCode();
    }
}
