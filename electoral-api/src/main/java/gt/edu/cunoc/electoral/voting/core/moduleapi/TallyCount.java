package gt.edu.cunoc.electoral.voting.core.moduleapi;

// Votos de una opción (o en blanco) para un cargo en un municipio. En blanco no hay candidatura ni partido
public record TallyCount(String municipalityCode, String position, boolean blank, Long candidacyId,
        String candidateNames, String partyName, String partyAcronym, long votes) {
}
