package gt.edu.cunoc.electoral.shared.time;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class GuatemalaTimeTests {

    @Test
    void isAdultOnTheEighteenthBirthdayInGuatemala() {
        // 2027-06-20 05:00 UTC es todavía 19 de junio en Guatemala (UTC−6).
        Instant earlyMorningUtc = Instant.parse("2027-06-20T05:00:00Z");
        Instant guatemalaMorning = Instant.parse("2027-06-20T13:00:00Z");

        assertThat(GuatemalaTime.isAdultOn(LocalDate.of(2009, 6, 20), earlyMorningUtc)).isFalse();
        assertThat(GuatemalaTime.isAdultOn(LocalDate.of(2009, 6, 20), guatemalaMorning)).isTrue();
    }

    @Test
    void leapDayBirthsTurnEighteenOnFebruary28th() {
        LocalDate leapDay = LocalDate.of(2008, 2, 29);

        assertThat(GuatemalaTime.isAdultOn(leapDay, Instant.parse("2026-02-27T18:00:00Z"))).isFalse();
        assertThat(GuatemalaTime.isAdultOn(leapDay, Instant.parse("2026-02-28T18:00:00Z"))).isTrue();
    }
}
