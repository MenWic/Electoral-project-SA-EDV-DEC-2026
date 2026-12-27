package gt.edu.cunoc.electoral.voting.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class ElectionCopyTests {
    private static final Instant CLOSES_AT = Instant.parse("2027-06-20T00:00:00Z");
    private static final Instant BEFORE_CLOSING = CLOSES_AT.minusSeconds(1);

    private final ElectionCopy election = ElectionCopy.programmed(7L, "GT-2027", "Elecciones Generales", CLOSES_AT);

    @Test
    void receivesVotesOnlyWhileOpenAndBeforeTheClosingTime() {
        assertThatThrownBy(() -> election.requireVotingOpen(BEFORE_CLOSING))
                .hasMessage("No es posible votar con la elección en PROGRAMADA.");

        election.open();

        assertThatCode(() -> election.requireVotingOpen(BEFORE_CLOSING)).doesNotThrowAnyException();
        assertThatThrownBy(() -> election.requireVotingOpen(CLOSES_AT))
                .isInstanceOf(ElectionOperationNotAllowedException.class)
                .hasMessageStartingWith("El plazo para votar venció el ");
    }

    @Test
    void aLateOpeningDoesNotReopenAClosedElection() {
        election.close();
        election.open();

        assertThat(election.getStatus()).isEqualTo(ElectionStatus.CERRADA);
        assertThatThrownBy(() -> election.requireVotingOpen(BEFORE_CLOSING))
                .hasMessage("No es posible votar con la elección en CERRADA.");
    }

    @Test
    void publishesResultsOnlyWhenClosed() {
        election.open();
        assertThatThrownBy(election::requireClosed).isInstanceOf(ElectionOperationNotAllowedException.class);

        election.close();
        assertThatCode(election::requireClosed).doesNotThrowAnyException();
    }
}
