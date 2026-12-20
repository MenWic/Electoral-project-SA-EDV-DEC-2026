package gt.edu.cunoc.electoral.elections.usecases.transition.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionClosed;
import gt.edu.cunoc.electoral.elections.domain.Election;
import gt.edu.cunoc.electoral.elections.domain.ElectionCalendar;
import gt.edu.cunoc.electoral.elections.domain.ElectionStatus;
import gt.edu.cunoc.electoral.elections.domain.InvalidElectionTransitionException;
import gt.edu.cunoc.electoral.elections.support.InMemoryElectionRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class TransitionElectionUseCaseTests {
    private static final Instant STARTS = Instant.parse("2027-06-01T14:00:00Z");
    private static final Instant CLOSES = STARTS.plusSeconds(3600);

    private final InMemoryElectionRepository elections = new InMemoryElectionRepository();
    private final RecordingEventPublisher events = new RecordingEventPublisher();

    @Test
    void closingPublishesElectionClosed() {
        Election open = givenElection(ElectionStatus.ABIERTA);

        var result = useCaseAt(CLOSES).execute(new TransitionElectionCommand("gt-2027", ElectionTransition.CLOSE));

        assertThat(result.status()).isEqualTo("CERRADA");
        assertThat(result.resultsPublication()).isEqualTo("SIN_PUBLICAR");
        assertThat(events.published).containsExactly(new ElectionClosed(open.getId()));
    }

    @Test
    void openingPublishesNothing() {
        givenElection(ElectionStatus.PROGRAMADA);

        var result = useCaseAt(STARTS).execute(new TransitionElectionCommand("GT-2027", ElectionTransition.OPEN));

        assertThat(result.status()).isEqualTo("ABIERTA");
        assertThat(events.published).isEmpty();
    }

    @Test
    void rejectedTransitionKeepsStateAndPublishesNothing() {
        givenElection(ElectionStatus.ABIERTA);

        assertThatThrownBy(() -> useCaseAt(CLOSES.minusSeconds(1))
                .execute(new TransitionElectionCommand("GT-2027", ElectionTransition.CLOSE)))
                .isInstanceOf(InvalidElectionTransitionException.class);
        assertThat(elections.findByCode("GT-2027").orElseThrow().getStatus()).isEqualTo(ElectionStatus.ABIERTA);
        assertThat(events.published).isEmpty();
    }

    private Election givenElection(ElectionStatus status) {
        var calendar = new ElectionCalendar(STARTS.minusSeconds(300), STARTS.minusSeconds(200),
                STARTS.minusSeconds(100), STARTS, CLOSES);
        return elections.save(new Election(null, "GT-2027", "Generales 2027", calendar, status, null));
    }

    private TransitionElectionUseCase useCaseAt(Instant now) {
        return new TransitionElectionUseCase(elections, events, Clock.fixed(now, ZoneOffset.UTC));
    }

    private static final class RecordingEventPublisher implements ApplicationEventPublisher {
        private final List<Object> published = new ArrayList<>();

        @Override
        public void publishEvent(Object event) {
            published.add(event);
        }
    }
}
