package gt.edu.cunoc.electoral.elections.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class SeatReservationTests {
    private static final UUID SAGA = UUID.fromString("0f8fad5b-d9cb-469f-a165-70867728950e");

    @Test
    void returnsItsTableWhileActive() {
        var reservation = SeatReservation.reserve(SAGA, 7L);

        assertThat(reservation.reservedTableId()).isEqualTo(7L);
    }

    @Test
    void releasesItsSeatOnlyOnce() {
        var reservation = SeatReservation.reserve(SAGA, 7L);

        assertThat(reservation.release()).isTrue();
        assertThat(reservation.release()).isFalse();
    }

    @Test
    void rejectsTheReservationThatArrivesAfterItsRelease() {
        var reservation = SeatReservation.releasedBeforeArriving(SAGA);

        assertThatThrownBy(reservation::reservedTableId).isInstanceOf(SeatReservationReleasedException.class);
        assertThat(reservation.release()).isFalse();
    }
}
