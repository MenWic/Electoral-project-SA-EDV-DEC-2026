package gt.edu.cunoc.electoral.voting.domain;

// Una candidatura aprobada tal como quedó en la papeleta al programar. ALCALDIA lleva municipio
public record BallotOption(Long id, Long electionId, Long candidacyId, Position position, String municipalityCode,
        String candidateNames, String partyName, String partyAcronym) {

    public static BallotOption copyOf(Long electionId, Long candidacyId, Position position, String municipalityCode,
            String candidateNames, String partyName, String partyAcronym) {
        return new BallotOption(null, electionId, candidacyId, position, municipalityCode, candidateNames, partyName,
                partyAcronym);
    }

    // Una presidencial se ofrece en todo el país; una alcaldía, solo en su municipio
    public boolean isOfferedIn(String municipality) {
        return position == Position.PRESIDENCIA || municipality.equals(municipalityCode);
    }
}
