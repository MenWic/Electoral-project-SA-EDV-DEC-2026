package gt.edu.cunoc.electoral.elections.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ElectionTests {
    private static final Instant STARTS = Instant.parse("2027-06-01T14:00:00Z");
    private static final Instant CLOSES = STARTS.plusSeconds(3600);
    private static final ElectionCalendar CALENDAR = new ElectionCalendar(STARTS.minusSeconds(300),
            STARTS.minusSeconds(200), STARTS.minusSeconds(100), STARTS, CLOSES);

    @Test
    void startsInConfigurationWithoutPublication() {
        Election election = Election.configure("GT-2027", "Generales 2027", CALENDAR);

        assertThat(election.getStatus()).isEqualTo(ElectionStatus.CONFIGURACION);
        assertThat(election.publicationState()).isNull();
    }

    @Test
    void reschedulesOnlyWhileInConfiguration() {
        Election election = in(ElectionStatus.PROGRAMADA);

        assertThatThrownBy(() -> election.reschedule("Otro", CALENDAR))
                .isInstanceOf(ElectionNotEditableException.class);
    }

    private static final Instant CANDIDACY_DEADLINE = STARTS.minusSeconds(200);
    private static final ScheduleReadiness READY = new ScheduleReadiness(true, List.of(), true, Set.of());

    @Test
    void schedulesExactlyAtTheCandidacyDeadline() {
        Election election = in(ElectionStatus.CONFIGURACION);

        election.schedule(CANDIDACY_DEADLINE, READY);

        assertThat(election.getStatus()).isEqualTo(ElectionStatus.PROGRAMADA);
    }

    @Test
    void rejectsSchedulingBeforeTheCandidacyDeadline() {
        Election election = in(ElectionStatus.CONFIGURACION);

        assertThatThrownBy(() -> election.schedule(CANDIDACY_DEADLINE.minusSeconds(1), READY))
                .isInstanceOf(InvalidElectionTransitionException.class);
    }

    @Test
    void rejectsSchedulingAndNamesEverythingMissing() {
        Election election = in(ElectionStatus.CONFIGURACION);
        var incomplete = new ScheduleReadiness(true, List.of("C-2"), false, Set.of("0901"));

        assertThatThrownBy(() -> election.schedule(CANDIDACY_DEADLINE, incomplete))
                .isInstanceOf(InvalidElectionTransitionException.class)
                .hasMessageContaining("C-2").hasMessageContaining("presidencial").hasMessageContaining("0901");
        assertThat(election.getStatus()).isEqualTo(ElectionStatus.CONFIGURACION);
    }

    @Test
    void opensExactlyAtStart() {
        Election election = in(ElectionStatus.PROGRAMADA);

        election.open(STARTS);

        assertThat(election.getStatus()).isEqualTo(ElectionStatus.ABIERTA);
    }

    @Test
    void rejectsOpeningBeforeStart() {
        Election election = in(ElectionStatus.PROGRAMADA);

        assertThatThrownBy(() -> election.open(STARTS.minusSeconds(1)))
                .isInstanceOf(InvalidElectionTransitionException.class);
    }

    @Test
    void rejectsClosingBeforeClosingTime() {
        Election election = in(ElectionStatus.ABIERTA);

        assertThatThrownBy(() -> election.close(CLOSES.minusSeconds(1)))
                .isInstanceOf(InvalidElectionTransitionException.class);
    }

    @Test
    void rejectsSkippingPhases() {
        Election election = in(ElectionStatus.CONFIGURACION);

        assertThatThrownBy(() -> election.close(CLOSES)).isInstanceOf(InvalidElectionTransitionException.class);
    }

    @Test
    void publishesPreliminaryThenFinalResults() {
        Election election = in(ElectionStatus.ABIERTA);
        election.close(CLOSES);
        assertThat(election.publicationState()).isEqualTo(PublicationState.SIN_PUBLICAR);

        election.publishPreliminaryResults(CLOSES.plusSeconds(60));
        assertThat(election.publicationState()).isEqualTo(PublicationState.PRELIMINAR);

        election.publishFinalResults();
        assertThat(election.getStatus()).isEqualTo(ElectionStatus.PUBLICADA);
        assertThat(election.publicationState()).isEqualTo(PublicationState.DEFINITIVO);
    }

    @Test
    void requiresPreliminaryBeforeFinalResults() {
        Election election = in(ElectionStatus.CERRADA);

        assertThatThrownBy(election::publishFinalResults).isInstanceOf(InvalidElectionTransitionException.class);
    }

    @Test
    void rejectsPublishingPreliminaryResultsTwice() {
        Election election = in(ElectionStatus.CERRADA);
        election.publishPreliminaryResults(CLOSES);

        assertThatThrownBy(() -> election.publishPreliminaryResults(CLOSES))
                .isInstanceOf(InvalidElectionTransitionException.class);
    }

    private static Election in(ElectionStatus status) {
        return new Election(1L, "GT-2027", "Generales 2027", CALENDAR, status, null);
    }
}
