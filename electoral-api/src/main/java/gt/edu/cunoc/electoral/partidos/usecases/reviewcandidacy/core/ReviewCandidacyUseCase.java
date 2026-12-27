package gt.edu.cunoc.electoral.partidos.usecases.reviewcandidacy.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionOperation;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionGuard;
import gt.edu.cunoc.electoral.partidos.core.moduleapi.ReviewResolved;
import gt.edu.cunoc.electoral.partidos.core.port.out.ICandidacyRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IPartyRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IReviewRecordRepository;
import gt.edu.cunoc.electoral.partidos.core.readmodel.RequestStatus;
import gt.edu.cunoc.electoral.partidos.domain.Candidacy;
import gt.edu.cunoc.electoral.partidos.domain.Party;
import gt.edu.cunoc.electoral.partidos.domain.RequestType;
import gt.edu.cunoc.electoral.partidos.domain.ReviewRecord;
import java.time.Clock;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "revisar candidatura": el revisor aprueba, observa o rechaza una candidatura PENDIENTE
@Service
@Slf4j
public class ReviewCandidacyUseCase {
    private final IElectionGuard guard;
    private final IPartyRepository parties;
    private final ICandidacyRepository candidacies;
    private final IReviewRecordRepository reviews;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public ReviewCandidacyUseCase(IElectionGuard guard, IPartyRepository parties, ICandidacyRepository candidacies,
            IReviewRecordRepository reviews, ApplicationEventPublisher events, Clock clock) {
        this.guard = guard;
        this.parties = parties;
        this.candidacies = candidacies;
        this.reviews = reviews;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public RequestStatus execute(ReviewCandidacyCommand command) {
        // La elección se bloquea antes que la candidatura: con el mismo orden en todos los casos no hay interbloqueo
        guard.lockAndCheck(candidacies.electionOf(command.candidacyId()), ElectionOperation.REVIEW_REQUEST);
        Candidacy candidacy = candidacies.lock(command.candidacyId());
        candidacy.review().decide(command.decision(), command.reason(), command.reviewerAccountId(),
                clock.instant());
        candidacies.save(candidacy);
        ReviewRecord decision = candidacy.review().pendingRecords().getFirst();
        reviews.append(RequestType.CANDIDACY, candidacy.id(), candidacy.review().pendingRecords());
        Party party = parties.get(candidacy.partyId());
        events.publishEvent(ReviewResolved.ofCandidacy(candidacy.id(), party.representativeAccountId(),
                candidacy.candidateNames(), candidacy.position().name(), decision.toStatus().name(),
                decision.reason()));
        log.info("Candidatura {} revisada: {}", candidacy.id(), decision.toStatus());
        return new RequestStatus(candidacy.id(), candidacy.review().status());
    }
}
