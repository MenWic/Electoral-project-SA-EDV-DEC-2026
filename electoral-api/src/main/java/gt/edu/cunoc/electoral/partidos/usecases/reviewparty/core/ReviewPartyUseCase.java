package gt.edu.cunoc.electoral.partidos.usecases.reviewparty.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionOperation;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionGuard;
import gt.edu.cunoc.electoral.partidos.core.moduleapi.ReviewResolved;
import gt.edu.cunoc.electoral.partidos.core.port.out.IPartyRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IReviewRecordRepository;
import gt.edu.cunoc.electoral.partidos.core.readmodel.RequestStatus;
import gt.edu.cunoc.electoral.partidos.domain.Party;
import gt.edu.cunoc.electoral.partidos.domain.RequestType;
import gt.edu.cunoc.electoral.partidos.domain.ReviewRecord;
import java.time.Clock;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "revisar partido": el revisor aprueba, observa o rechaza una solicitud PENDIENTE
// El bloqueo de la fila evita que dos revisores decidan a la vez; notifications-service avisa al representante
@Service
@Slf4j
public class ReviewPartyUseCase {
    private final IElectionGuard guard;
    private final IPartyRepository parties;
    private final IReviewRecordRepository reviews;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public ReviewPartyUseCase(IElectionGuard guard, IPartyRepository parties, IReviewRecordRepository reviews,
            ApplicationEventPublisher events, Clock clock) {
        this.guard = guard;
        this.parties = parties;
        this.reviews = reviews;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public RequestStatus execute(ReviewPartyCommand command) {
        guard.lockAndCheck(parties.electionOf(command.partyId()), ElectionOperation.REVIEW_REQUEST);
        Party party = parties.lock(command.partyId());
        party.review().decide(command.decision(), command.reason(), command.reviewerAccountId(), clock.instant());
        parties.save(party);
        ReviewRecord decision = party.review().pendingRecords().getFirst();
        reviews.append(RequestType.PARTY, party.id(), party.review().pendingRecords());
        events.publishEvent(ReviewResolved.ofParty(party.id(), party.representativeAccountId(), party.name(),
                decision.toStatus().name(), decision.reason()));
        log.info("Partido {} revisado: {}", party.id(), decision.toStatus());
        return new RequestStatus(party.id(), party.review().status());
    }
}
