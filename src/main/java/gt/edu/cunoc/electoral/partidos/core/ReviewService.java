package gt.edu.cunoc.electoral.partidos.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionOperation;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionGuard;
import gt.edu.cunoc.electoral.partidos.core.moduleapi.CandidacyReviewed;
import gt.edu.cunoc.electoral.partidos.core.moduleapi.PartyReviewed;
import gt.edu.cunoc.electoral.partidos.core.port.out.ICandidacyRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IPartyRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IReviewRecordRepository;
import gt.edu.cunoc.electoral.partidos.domain.Candidacy;
import gt.edu.cunoc.electoral.partidos.domain.Decision;
import gt.edu.cunoc.electoral.partidos.domain.Party;
import gt.edu.cunoc.electoral.partidos.domain.RequestType;
import java.time.Clock;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

// Serializa decisiones y publica el resultado en la transacción del trámite.
@Component
public class ReviewService {
    private final IPartyRepository parties;
    private final ICandidacyRepository candidates;
    private final IReviewRecordRepository reviews;
    private final IElectionGuard guard;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public ReviewService(IPartyRepository parties, ICandidacyRepository candidates, IReviewRecordRepository
            reviews, IElectionGuard guard, ApplicationEventPublisher events, Clock clock) {
        this.parties = parties;
        this.candidates = candidates;
        this.reviews = reviews;
        this.guard = guard;
        this.events = events;
        this.clock = clock;
    }

    public SubmissionResult party(Long id, Decision decision, String reason, Long by) {
        guard.lockAndCheck(parties.partyElection(id), ElectionOperation.REVIEW_REQUEST);
        Party party = parties.lock(id);
        party.review().decide(decision, reason, by, clock.instant());
        parties.save(party);
        reviews.append(RequestType.PARTY, id, party.review().pendingRecords());
        events.publishEvent(new PartyReviewed(id, party.representativeAccountId(), party.name(),
                party.review().status().name(), party.review().pendingRecords().getFirst().reason()));
        return new SubmissionResult(id, party.review().status());
    }

    public SubmissionResult candidate(Long id, Decision decision, String reason, Long by) {
        guard.lockAndCheck(candidates.candidateElection(id), ElectionOperation.REVIEW_REQUEST);
        Candidacy candidate = candidates.lockCandidate(id);
        Party party = parties.get(candidate.partyId());
        candidate.review().decide(decision, reason, by, clock.instant());
        candidates.save(candidate);
        reviews.append(RequestType.CANDIDACY, id, candidate.review().pendingRecords());
        events.publishEvent(new CandidacyReviewed(id, party.representativeAccountId(), candidate.candidateNames(),
                candidate.position().name(), candidate.review().status().name(),
                candidate.review().pendingRecords().getFirst().reason()));
        return new SubmissionResult(id, candidate.review().status());
    }
}
