package gt.edu.cunoc.electoral.voting.core.moduleapi;

// Una candidatura de la papeleta. ALCALDIA lleva municipio y PRESIDENCIA no
public record TallyOption(Long candidacyId, String position, String municipalityCode, String candidateNames,
        String partyName, String partyAcronym) {
}
