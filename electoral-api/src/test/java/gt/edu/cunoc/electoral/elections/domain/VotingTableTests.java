package gt.edu.cunoc.electoral.elections.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class VotingTableTests {
    @Test
    void takesOneSeatPerReservation() {
        var table = tableWith(2, 0);

        table.reserve();

        assertThat(table.getOccupied()).isEqualTo(1);
    }

    @Test
    void rejectsAReservationWhenFull() {
        var table = tableWith(2, 2);

        assertThatThrownBy(table::reserve).isInstanceOf(VotingTableFullException.class);
        assertThat(table.getOccupied()).isEqualTo(2);
    }

    @Test
    void offersTheReleasedSeatAgain() {
        var table = tableWith(1, 1);

        table.release();
        table.reserve();

        assertThat(table.getOccupied()).isEqualTo(1);
    }

    @Test
    void neverReleasesMoreSeatsThanTheOccupiedOnes() {
        var table = tableWith(2, 0);

        assertThatThrownBy(table::release).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void neverShrinksBelowItsOccupiedSeats() {
        var table = tableWith(3, 2);

        assertThatThrownBy(() -> table.resize(1)).isInstanceOf(IllegalArgumentException.class);
    }

    private static VotingTable tableWith(int capacity, int occupied) {
        return new VotingTable(1L, 1L, "M-1", capacity, occupied);
    }
}
