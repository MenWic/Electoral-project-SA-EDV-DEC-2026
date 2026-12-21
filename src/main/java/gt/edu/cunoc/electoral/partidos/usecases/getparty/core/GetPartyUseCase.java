package gt.edu.cunoc.electoral.partidos.usecases.getparty.core;

import gt.edu.cunoc.electoral.partidos.core.RequestAccess;
import gt.edu.cunoc.electoral.partidos.core.port.out.IPartyRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IReviewRecordRepository;
import gt.edu.cunoc.electoral.partidos.core.readmodel.PartyDetails;
import gt.edu.cunoc.electoral.partidos.core.readmodel.PartyView;
import gt.edu.cunoc.electoral.partidos.domain.Party;
import gt.edu.cunoc.electoral.partidos.domain.RequestType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "ver partido": el público ve solo aprobados; representante y personal ven también el historial
@Service
public class GetPartyUseCase {
    private final IPartyRepository parties;
    private final IReviewRecordRepository reviews;

    public GetPartyUseCase(IPartyRepository parties, IReviewRecordRepository reviews) {
        this.parties = parties;
        this.reviews = reviews;
    }

    @Transactional(readOnly = true)
    public PartyDetails execute(GetPartyQuery query) {
        Party party = parties.get(query.partyId());
        RequestAccess.requireVisible(party, party.review(), query.viewer());
        var view = new PartyView(party.id(), party.name(), party.acronym(), party.phone(),
                party.review().status().name());
        if (!RequestAccess.canSeePrivate(party, query.viewer())) {
            return new PartyDetails(view, null);
        }
        return new PartyDetails(view, reviews.history(RequestType.PARTY, party.id()));
    }
}
