package gt.edu.cunoc.electoral.voting.core;

import gt.edu.cunoc.electoral.partidos.core.moduleapi.ApprovedCandidacy;
import gt.edu.cunoc.electoral.partidos.core.moduleapi.ICandidacyLookup;
import gt.edu.cunoc.electoral.voting.core.port.out.IBallotOptionRepository;
import gt.edu.cunoc.electoral.voting.domain.BallotOption;
import gt.edu.cunoc.electoral.voting.domain.Position;
import org.springframework.stereotype.Component;

// Copia congelada de la papeleta de una elección programada. Idempotente: la usan la reacción a
// ElectionProgrammed y, como red de seguridad, la consulta de la papeleta y el voto si la reacción se perdió
@Component
public class BallotCopier {
    private final IBallotOptionRepository options;
    private final ICandidacyLookup candidacies;

    BallotCopier(IBallotOptionRepository options, ICandidacyLookup candidacies) {
        this.options = options;
        this.candidacies = candidacies;
    }

    public void ensureCopied(Long electionId) {
        if (options.existsFor(electionId)) {
            return;
        }
        options.insertMissing(candidacies.approvedCandidacies(electionId).stream()
                .map(candidacy -> toOption(electionId, candidacy))
                .toList());
    }

    private static BallotOption toOption(Long electionId, ApprovedCandidacy candidacy) {
        return BallotOption.copyOf(electionId, candidacy.candidacyId(), Position.valueOf(candidacy.position()),
                candidacy.municipalityCode(), candidacy.candidateNames(), candidacy.partyName(),
                candidacy.partyAcronym());
    }
}
