package gt.edu.cunoc.electoral.elections.core;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionOperation;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionOperationNotAllowedException;
import gt.edu.cunoc.electoral.elections.domain.Election;
import gt.edu.cunoc.electoral.elections.domain.ElectionCalendar;
import gt.edu.cunoc.electoral.elections.domain.ElectionStatus;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class ElectionOperationPolicyTests {
    private static final Instant PARTY = Instant.parse("2027-05-01T12:00:00Z");
    private static final ElectionCalendar CALENDAR = new ElectionCalendar(PARTY, PARTY.plusSeconds(100),
            PARTY.plusSeconds(200), PARTY.plusSeconds(300), PARTY.plusSeconds(400));

    @Test
    void allowsRegisteringPartiesUntilJustBeforeTheDeadline() {
        Election election = in(ElectionStatus.CONFIGURACION);

        assertThatCode(() -> ElectionOperationPolicy.ensureAllowed(election, ElectionOperation.REGISTER_PARTY,
                PARTY.minusMillis(1))).doesNotThrowAnyException();
    }

    @Test
    void rejectsRegisteringPartiesExactlyAtTheDeadline() {
        Election election = in(ElectionStatus.CONFIGURACION);

        assertThatThrownBy(() -> ElectionOperationPolicy.ensureAllowed(election, ElectionOperation.REGISTER_PARTY,
                PARTY)).isInstanceOf(ElectionOperationNotAllowedException.class).hasMessageContaining("venció");
    }

    @Test
    void rejectsEnrollingOutsideProgrammedPhase() {
        Election election = in(ElectionStatus.CONFIGURACION);

        assertThatThrownBy(() -> ElectionOperationPolicy.ensureAllowed(election, ElectionOperation.ENROLL,
                PARTY)).isInstanceOf(ElectionOperationNotAllowedException.class);
    }

    private static Election in(ElectionStatus status) {
        return new Election(1L, "GT-2027", "Generales 2027", CALENDAR, status);
    }
}
