package gt.edu.cunoc.electoral.elections.usecases.transitionelection.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionClosed;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionNotFoundException;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionOpened;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionProgrammed;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ICandidacyFacts;
import gt.edu.cunoc.electoral.elections.core.port.out.IElectionRepository;
import gt.edu.cunoc.electoral.elections.core.port.out.IVotingStructureQueryRepository;
import gt.edu.cunoc.electoral.elections.core.readmodel.CenterStructure;
import gt.edu.cunoc.electoral.elections.domain.Election;
import gt.edu.cunoc.electoral.elections.domain.ScheduleReadiness;
import gt.edu.cunoc.electoral.shared.messaging.OutgoingEvent;
import java.time.Clock;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "ejecutar transición": el agregado valida condición y calendario
// El bloqueo exclusivo espera a las revisiones e inscripciones en curso (toman FOR SHARE) y a los cambios de
// estructura (toman el mismo bloqueo): programar valida datos que ya no cambian
// Los demás servicios se enteran por el Outbox, que se confirma junto con la transición
@Service
@Slf4j
public class TransitionElectionUseCase {
    private final IElectionRepository elections;
    private final IVotingStructureQueryRepository structure;
    private final ICandidacyFacts candidacies;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public TransitionElectionUseCase(IElectionRepository elections, IVotingStructureQueryRepository structure,
            ICandidacyFacts candidacies, ApplicationEventPublisher events, Clock clock) {
        this.elections = elections;
        this.structure = structure;
        this.candidacies = candidacies;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public TransitionElectionResult execute(TransitionElectionCommand command) {
        Election election = elections.findByCodeForUpdate(command.code()).orElseThrow(ElectionNotFoundException::new);
        Instant now = clock.instant();
        switch (command.transition()) {
            case SCHEDULE -> election.schedule(now, readinessOf(election.getId()));
            case OPEN -> election.open(now);
            case CLOSE -> election.close(now);
        }
        Election saved = elections.save(election);
        log.info("Elección {}: transición {} aplicada, estado {}", saved.getCode(), command.transition(),
                saved.getStatus());
        events.publishEvent(eventOf(command.transition(), saved));
        return new TransitionElectionResult(saved.getCode(), saved.getStatus().name());
    }

    private OutgoingEvent eventOf(ElectionTransition transition, Election election) {
        return switch (transition) {
            case SCHEDULE -> new ElectionProgrammed(election.getId(), election.getCode(), election.getName(),
                    election.getCalendar().enrollmentDeadline(), election.getCalendar().startsAt(),
                    election.getCalendar().closesAt(), candidacies.approvedCandidacies(election.getId()));
            case OPEN -> new ElectionOpened(election.getId());
            case CLOSE -> new ElectionClosed(election.getId());
        };
    }

    private ScheduleReadiness readinessOf(Long electionId) {
        List<CenterStructure> centers = structure.structureOf(electionId);
        List<String> centersWithoutTables = centers.stream()
                .filter(center -> center.tables().isEmpty())
                .map(CenterStructure::code)
                .toList();
        Set<String> municipalitiesWithoutMayor = new HashSet<>(centers.stream()
                .map(CenterStructure::municipalityCode)
                .toList());
        municipalitiesWithoutMayor.removeAll(candidacies.municipalitiesWithApprovedMayorCandidacy(electionId));
        return new ScheduleReadiness(!centers.isEmpty(), centersWithoutTables,
                candidacies.hasApprovedPresidentialCandidacy(electionId), municipalitiesWithoutMayor);
    }
}
