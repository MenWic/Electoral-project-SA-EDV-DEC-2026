package gt.edu.cunoc.electoral.voting.usecases.getmyballot.core;

import java.util.List;

// La papeleta del votante: presidenciales y alcaldías de su municipio. El voto en blanco siempre está disponible
public record MyBallotResult(String electionCode, String municipalityCode, List<Option> presidency,
        List<Option> mayor) {

    public record Option(Long optionId, String candidateNames, String partyName, String partyAcronym) { }
}
