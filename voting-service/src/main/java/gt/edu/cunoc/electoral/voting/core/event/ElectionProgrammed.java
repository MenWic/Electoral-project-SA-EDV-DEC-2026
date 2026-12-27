package gt.edu.cunoc.electoral.voting.core.event;

import gt.edu.cunoc.electoral.voting.domain.Position;
import java.time.Instant;
import java.util.List;

// Lo que voting usa de EleccionProgramada: la elección y su papeleta ya congelada
public record ElectionProgrammed(Long electionId, String code, String name, Instant closesAt,
        List<Candidacy> options) {

    // ALCALDIA lleva municipio y PRESIDENCIA no
    public record Candidacy(Long candidacyId, Position position, String municipalityCode, String candidateNames,
            String partyName, String partyAcronym) { }
}
