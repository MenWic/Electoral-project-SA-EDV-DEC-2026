package gt.edu.cunoc.electoral.partidos.usecases.getcandidacy.core;

import gt.edu.cunoc.electoral.partidos.core.RequestAccess;
import gt.edu.cunoc.electoral.partidos.core.port.out.ICandidacyRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IPartyRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IReviewRecordRepository;
import gt.edu.cunoc.electoral.partidos.core.readmodel.CandidacyDetails;
import gt.edu.cunoc.electoral.partidos.core.readmodel.CandidacyView;
import gt.edu.cunoc.electoral.partidos.domain.Candidacy;
import gt.edu.cunoc.electoral.partidos.domain.Party;
import gt.edu.cunoc.electoral.partidos.domain.RequestType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "ver candidatura": el público ve solo aprobadas; representante y personal ven el historial
@Service
public class GetCandidacyUseCase {
    private final IPartyRepository parties;
    private final ICandidacyRepository candidacies;
    private final IReviewRecordRepository reviews;

    public GetCandidacyUseCase(IPartyRepository parties, ICandidacyRepository candidacies,
            IReviewRecordRepository reviews) {
        this.parties = parties;
        this.candidacies = candidacies;
        this.reviews = reviews;
    }

    @Transactional(readOnly = true)
    public CandidacyDetails execute(GetCandidacyQuery query) {
        Candidacy candidacy = candidacies.get(query.candidacyId());
        Party party = parties.get(candidacy.partyId());
        RequestAccess.requireVisible(party, candidacy.review(), query.viewer());
        String municipality = candidacy.municipalityCode() == null ? null : candidacy.municipalityCode().value();
        var view = new CandidacyView(candidacy.id(), candidacy.partyId(), candidacy.candidateNames(),
                candidacy.position().name(), municipality, candidacy.review().status().name());
        if (!RequestAccess.canSeePrivate(party, query.viewer())) {
            return new CandidacyDetails(view, null);
        }
        return new CandidacyDetails(view, reviews.history(RequestType.CANDIDACY, candidacy.id()));
    }
}
