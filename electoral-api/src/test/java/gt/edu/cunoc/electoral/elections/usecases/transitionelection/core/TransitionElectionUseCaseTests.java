package gt.edu.cunoc.electoral.elections.usecases.transitionelection.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ApprovedCandidacy;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionClosed;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionOpened;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionProgrammed;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ICandidacyFacts;
import gt.edu.cunoc.electoral.elections.core.readmodel.CenterStructure;
import gt.edu.cunoc.electoral.elections.core.readmodel.CenterStructure.TableCapacity;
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
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class TransitionElectionUseCaseTests {
    private static final Instant STARTS = Instant.parse("2027-06-01T14:00:00Z");
    private static final Instant CANDIDACY_DEADLINE = STARTS.minusSeconds(200);
    private static final Instant CLOSES = STARTS.plusSeconds(3600);
    private static final ApprovedCandidacy MAYOR = new ApprovedCandidacy(1L, "ALCALDIA", "0101", "Luis Pérez",
            "Partido Azul", "PAZ");

    private final InMemoryElectionRepository elections = new InMemoryElectionRepository();
    private final RecordingEventPublisher events = new RecordingEventPublisher();
    private final List<CenterStructure> centers = new ArrayList<>();

    @Test
    void closingPublishesElectionClosed() {
        Election open = givenElection(ElectionStatus.ABIERTA);

        var result = useCaseAt(CLOSES).execute(new TransitionElectionCommand("gt-2027", ElectionTransition.CLOSE));

        assertThat(result.status()).isEqualTo("CERRADA");
        assertThat(events.published).containsExactly(new ElectionClosed(open.getId()));
    }

    @Test
    void schedulingChecksStructureAndCandidaciesAndPublishesElectionProgrammed() {
        Election election = givenElection(ElectionStatus.CONFIGURACION);
        centers.add(center("C-1", "0101", true));

        var result = useCaseAt(CANDIDACY_DEADLINE)
                .execute(new TransitionElectionCommand("GT-2027", ElectionTransition.SCHEDULE));

        assertThat(result.status()).isEqualTo("PROGRAMADA");
        assertThat(events.published).containsExactly(new ElectionProgrammed(election.getId(), "GT-2027",
                "Generales 2027", STARTS.minusSeconds(100), STARTS, CLOSES, List.of(MAYOR)));
    }

    @Test
    void schedulingFailsForACenterWithoutTablesAndPublishesNothing() {
        givenElection(ElectionStatus.CONFIGURACION);
        centers.add(center("C-1", "0101", false));

        assertThatThrownBy(() -> useCaseAt(CANDIDACY_DEADLINE)
                .execute(new TransitionElectionCommand("GT-2027", ElectionTransition.SCHEDULE)))
                .isInstanceOf(InvalidElectionTransitionException.class).hasMessageContaining("C-1");
        assertThat(events.published).isEmpty();
    }

    @Test
    void openingPublishesElectionOpened() {
        Election programmed = givenElection(ElectionStatus.PROGRAMADA);

        var result = useCaseAt(STARTS).execute(new TransitionElectionCommand("GT-2027", ElectionTransition.OPEN));

        assertThat(result.status()).isEqualTo("ABIERTA");
        assertThat(events.published).containsExactly(new ElectionOpened(programmed.getId()));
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
        var calendar = new ElectionCalendar(STARTS.minusSeconds(300), CANDIDACY_DEADLINE,
                STARTS.minusSeconds(100), STARTS, CLOSES);
        return elections.save(new Election(null, "GT-2027", "Generales 2027", calendar, status));
    }

    private TransitionElectionUseCase useCaseAt(Instant now) {
        return new TransitionElectionUseCase(elections, electionId -> centers, new ApprovedEverywhere(), events,
                Clock.fixed(now, ZoneOffset.UTC));
    }

    private static CenterStructure center(String code, String municipalityCode, boolean withTable) {
        List<TableCapacity> tables = withTable ? List.of(new TableCapacity("M-1", 10)) : List.of();
        return new CenterStructure(code, "Escuela", "Zona 1", "01", municipalityCode, 10, tables);
    }

    // Partidos con presidencial y alcaldía aprobadas en el único municipio de las pruebas
    private static final class ApprovedEverywhere implements ICandidacyFacts {
        @Override
        public boolean hasActiveMayorCandidacies(Long electionId, String municipalityCode) {
            return true;
        }

        @Override
        public boolean hasApprovedPresidentialCandidacy(Long electionId) {
            return true;
        }

        @Override
        public Set<String> municipalitiesWithApprovedMayorCandidacy(Long electionId) {
            return Set.of("0101");
        }

        @Override
        public List<ApprovedCandidacy> approvedCandidacies(Long electionId) {
            return List.of(MAYOR);
        }
    }

    private static final class RecordingEventPublisher implements ApplicationEventPublisher {
        private final List<Object> published = new ArrayList<>();

        @Override
        public void publishEvent(Object event) {
            published.add(event);
        }
    }
}
