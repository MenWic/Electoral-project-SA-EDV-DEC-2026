package gt.edu.cunoc.electoral.partidos.usecases.myrequests.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionLookup;
import gt.edu.cunoc.electoral.partidos.core.port.out.IRequestQueryRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IReviewRecordRepository;
import gt.edu.cunoc.electoral.partidos.core.readmodel.CandidacyDetails;
import gt.edu.cunoc.electoral.partidos.core.readmodel.CandidacyView;
import gt.edu.cunoc.electoral.partidos.core.readmodel.OwnRequests;
import gt.edu.cunoc.electoral.partidos.core.readmodel.PartyDetails;
import gt.edu.cunoc.electoral.partidos.core.readmodel.PartyView;
import gt.edu.cunoc.electoral.partidos.domain.RequestType;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "mis solicitudes": el representante ve su partido y sus candidaturas con el historial
@Service
public class MyRequestsUseCase {
    // Un representante tiene un partido activo y pocas candidaturas: una página basta
    private static final int MAX_OWN_REQUESTS = 100;

    private final IElectionLookup elections;
    private final IRequestQueryRepository queries;
    private final IReviewRecordRepository reviews;

    public MyRequestsUseCase(IElectionLookup elections, IRequestQueryRepository queries,
            IReviewRecordRepository reviews) {
        this.elections = elections;
        this.queries = queries;
        this.reviews = reviews;
    }

    @Transactional(readOnly = true)
    public OwnRequests execute(MyRequestsQuery query) {
        Long electionId = elections.getByCode(query.electionCode()).id();
        Long owner = query.representativeAccountId();
        return new OwnRequests(partiesOf(electionId, owner), candidaciesOf(electionId, owner));
    }

    private List<PartyDetails> partiesOf(Long electionId, Long owner) {
        var parties = queries.listParties(electionId, null, owner, 0, MAX_OWN_REQUESTS);
        var histories = reviews.histories(RequestType.PARTY, parties.stream().map(PartyView::id).toList());
        return parties.stream()
                .map(party -> new PartyDetails(party, histories.getOrDefault(party.id(), List.of())))
                .toList();
    }

    private List<CandidacyDetails> candidaciesOf(Long electionId, Long owner) {
        var candidacies = queries.listCandidacies(electionId, null, owner, null, null, 0, MAX_OWN_REQUESTS);
        var histories = reviews.histories(RequestType.CANDIDACY,
                candidacies.stream().map(CandidacyView::id).toList());
        return candidacies.stream()
                .map(candidacy -> new CandidacyDetails(candidacy, histories.getOrDefault(candidacy.id(), List.of())))
                .toList();
    }
}
