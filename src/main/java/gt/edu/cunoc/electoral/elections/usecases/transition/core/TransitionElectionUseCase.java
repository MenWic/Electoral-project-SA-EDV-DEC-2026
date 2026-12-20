package gt.edu.cunoc.electoral.elections.usecases.transition.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionClosed;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionNotFoundException;
import gt.edu.cunoc.electoral.elections.core.port.out.IElectionRepository;
import gt.edu.cunoc.electoral.elections.domain.Election;
import java.time.Clock;
import java.time.Instant;
import org.springframework.context.ApplicationEventPublisher;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "ejecutar transición": el agregado valida condición y calendario.
// FOR UPDATE hace que cerrar espere a los votos en curso (que toman FOR SHARE).
@Service
@Slf4j
public class TransitionElectionUseCase {
    private final IElectionRepository elections;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public TransitionElectionUseCase(IElectionRepository elections, ApplicationEventPublisher events, Clock clock) {
        this.elections = elections;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public TransitionElectionResult execute(TransitionElectionCommand command) {
        Election election = elections.findByCodeForUpdate(command.code()).orElseThrow(ElectionNotFoundException::new);
        Instant now = clock.instant();
        switch (command.transition()) {
            case OPEN -> election.open(now);
            case CLOSE -> election.close(now);
            case PUBLISH_PRELIMINARY_RESULTS -> election.publishPreliminaryResults(now);
            case PUBLISH_FINAL_RESULTS -> election.publishFinalResults();
        }
        Election saved = elections.save(election);
        log.info("Elección {}: transición {} aplicada, estado {}", saved.getCode(), command.transition(),
                saved.getStatus());
        if (command.transition() == ElectionTransition.CLOSE) {
            // Los módulos que reaccionan lo hacen después del commit (escrutinio y reordenamiento).
            events.publishEvent(new ElectionClosed(saved.getId()));
        }
        var publication = saved.publicationState();
        return new TransitionElectionResult(saved.getCode(), saved.getStatus().name(),
                publication == null ? null : publication.name());
    }
}
