package gt.edu.cunoc.electoral.voting.domain;

// Votos de una opción (o en blanco, sin candidatura) para un cargo en un municipio
public record TallyRow(String municipalityCode, Position position, Long candidacyId, String candidateNames,
        String partyName, String partyAcronym, long votes) {

    public static TallyRow of(String municipalityCode, BallotOption option, long votes) {
        return new TallyRow(municipalityCode, option.position(), option.candidacyId(), option.candidateNames(),
                option.partyName(), option.partyAcronym(), votes);
    }

    public static TallyRow blank(String municipalityCode, Position position, long votes) {
        return new TallyRow(municipalityCode, position, null, null, null, null, votes);
    }

    public boolean isBlank() {
        return candidacyId == null;
    }

    // Los dos primeros dígitos del municipio son su departamento
    public String departmentCode() {
        return municipalityCode.substring(0, 2);
    }
}
