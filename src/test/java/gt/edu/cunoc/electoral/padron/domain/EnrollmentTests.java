package gt.edu.cunoc.electoral.padron.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class EnrollmentTests {
    private static final Instant STARTS = Instant.parse("2027-06-20T13:00:00Z");
    private static final Instant NOW = Instant.parse("2027-05-01T15:00:00Z");

    @Test
    void requestsEnrollmentForEnabledAdult() {
        Enrollment enrollment = request(true, LocalDate.of(1990, 1, 1));

        assertThat(enrollment.isEnabledVerified()).isTrue();
        assertThat(enrollment.getMunicipalityCode()).isEqualTo("0101");
        assertThat(enrollment.getTableSeatId()).isNull();
    }

    @Test
    void rejectsCitizenNotEnabled() {
        assertThatThrownBy(() -> request(false, LocalDate.of(1990, 1, 1)))
                .isInstanceOf(CitizenNotEnabledException.class);
    }

    @Test
    void rejectsCitizenUnder18OnElectionDay() {
        assertThatThrownBy(() -> request(true, LocalDate.of(2009, 6, 21)))
                .isInstanceOf(UnderageCitizenException.class);
    }

    @Test
    void assignsOnlyASeatOfItsMunicipality() {
        Enrollment enrollment = request(true, LocalDate.of(1990, 1, 1));
        TableSeat elsewhere = new TableSeat(7L, 1L, 3L, "M-1", 2L, "C-1", "Centro", "Zona 1", "09", "0901", 10, 0);
        TableSeat local = new TableSeat(8L, 1L, 4L, "M-1", 5L, "C-2", "Centro", "Zona 1", "01", "0101", 10, 0);

        assertThatThrownBy(() -> enrollment.assignTo(elsewhere)).isInstanceOf(IllegalArgumentException.class);
        enrollment.assignTo(local);
        assertThat(enrollment.getTableSeatId()).isEqualTo(8L);
    }

    private static Enrollment request(boolean enabled, LocalDate birthDate) {
        return Enrollment.request(1L, 10L, "1234567890101", "0101", enabled, birthDate, STARTS, NOW);
    }
}
