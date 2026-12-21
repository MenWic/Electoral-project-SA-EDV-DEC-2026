package gt.edu.cunoc.electoral.partidos.usecases.myrequests.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionLookup;
import gt.edu.cunoc.electoral.partidos.core.port.out.IRequestQueryRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IReviewRecordRepository;
import gt.edu.cunoc.electoral.partidos.core.readmodel.CandidacyDetails;
import gt.edu.cunoc.electoral.partidos.core.readmodel.OwnRequests;
import gt.edu.cunoc.electoral.partidos.core.readmodel.PartyDetails;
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
        List<PartyDetails> parties = queries.listParties(electionId, null, owner, 0, MAX_OWN_REQUESTS).stream()
                .map(party -> new PartyDetails(party, reviews.history(RequestType.PARTY, party.id())))
                .toList();
        List<CandidacyDetails> candidacies = queries
                .listCandidacies(electionId, null, owner, null, null, 0, MAX_OWN_REQUESTS).stream()
                .map(candidacy -> new CandidacyDetails(candidacy,
                        reviews.history(RequestType.CANDIDACY, candidacy.id())))
                .toList();
        return new OwnRequests(parties, candidacies);
    }
}
