package gt.edu.cunoc.electoral.padron.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import gt.edu.cunoc.electoral.shared.values.Cui;
import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;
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
        assertThat(enrollment.getMunicipalityCode()).isEqualTo(new MunicipalityCode("0101"));
        assertThat(enrollment.getAssignedTable()).isNull();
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
    void assignsOnlyATableOfItsMunicipality() {
        Enrollment enrollment = request(true, LocalDate.of(1990, 1, 1));
        var elsewhere = new AssignedTable(3L, "M-1", "C-1", "Centro", "Zona 1", "09",
                new MunicipalityCode("0901"));
        var local = new AssignedTable(4L, "M-1", "C-2", "Centro", "Zona 1", "01",
                new MunicipalityCode("0101"));

        assertThatThrownBy(() -> enrollment.assignTo(elsewhere)).isInstanceOf(IllegalArgumentException.class);
        enrollment.assignTo(local);
        assertThat(enrollment.getAssignedTable()).isEqualTo(local);
    }

    private static Enrollment request(boolean enabled, LocalDate birthDate) {
        return Enrollment.request(1L, 10L, new Cui("1234567890101"), new MunicipalityCode("0101"), enabled,
                birthDate, STARTS, NOW);
    }
}
