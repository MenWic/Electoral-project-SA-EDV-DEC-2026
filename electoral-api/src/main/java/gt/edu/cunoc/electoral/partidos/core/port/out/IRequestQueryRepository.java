package gt.edu.cunoc.electoral.partidos.core.port.out;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ApprovedCandidacy;
import gt.edu.cunoc.electoral.partidos.core.readmodel.CandidacyView;
import gt.edu.cunoc.electoral.partidos.core.readmodel.PartyView;
import gt.edu.cunoc.electoral.partidos.domain.Position;
import gt.edu.cunoc.electoral.partidos.domain.ReviewStatus;
import java.util.List;
import java.util.Set;

// Lecturas en SQL del esquema partidos; un filtro en null no filtra
public interface IRequestQueryRepository {
    // excludedId deja fuera la propia solicitud al corregirla
    boolean isPartyTaken(Long electionId, Long excludedId, String name, String acronym, Long representativeAccountId);

    boolean isCandidacyTaken(Long electionId, Long excludedId, String candidateCui, Position position,
            String municipalityCode, Long partyId);

    boolean hasActiveMayorCandidacy(Long electionId, String municipalityCode);

    boolean hasApprovedPresidentialCandidacy(Long electionId);

    Set<String> municipalitiesWithApprovedMayor(Long electionId);

    List<ApprovedCandidacy> approvedCandidacies(Long electionId);

    List<PartyView> listParties(Long electionId, ReviewStatus status, Long representativeAccountId, int page,
            int size);

    List<CandidacyView> listCandidacies(Long electionId, ReviewStatus status, Long representativeAccountId,
            Position position, String municipalityCode, int page, int size);
}
