package gt.edu.cunoc.electoral.elections.domain;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class ElectionCalendarTests {
    private static final Instant T0 = Instant.parse("2027-01-01T12:00:00Z");

    @Test
    void acceptsEnrollmentDeadlineEqualToStart() {
        assertThatCode(() -> new ElectionCalendar(T0, T0.plusSeconds(60), T0.plusSeconds(120),
                T0.plusSeconds(120), T0.plusSeconds(180))).doesNotThrowAnyException();
    }

    @Test
    void rejectsCandidacyDeadlineBeforePartyDeadline() {
        assertThatThrownBy(() -> new ElectionCalendar(T0.plusSeconds(60), T0, T0.plusSeconds(120),
                T0.plusSeconds(180), T0.plusSeconds(240))).isInstanceOf(InvalidElectionCalendarException.class);
    }

    @Test
    void rejectsCloseEqualToStart() {
        assertThatThrownBy(() -> new ElectionCalendar(T0, T0.plusSeconds(60), T0.plusSeconds(120),
                T0.plusSeconds(180), T0.plusSeconds(180))).isInstanceOf(InvalidElectionCalendarException.class);
    }
}
