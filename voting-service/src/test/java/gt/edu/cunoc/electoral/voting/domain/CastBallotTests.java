package gt.edu.cunoc.electoral.voting.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CastBallotTests {
    private static final MunicipalityCode MUNICIPALITY = new MunicipalityCode("0101");
    private static final BallotOption PRESIDENT = new BallotOption(1L, 7L, 100L, Position.PRESIDENCIA, null,
            "Ana López", "Partido Azul", "PAZ");
    private static final BallotOption MAYOR = new BallotOption(2L, 7L, 200L, Position.ALCALDIA, MUNICIPALITY,
            "Luis Pérez", "Partido Azul", "PAZ");
    private static final List<BallotOption> BALLOT = List.of(PRESIDENT, MAYOR);

    @Test
    void acceptsOneOptionPerPositionIncludingBlank() {
        var ballot = CastBallot.cast(UUID.randomUUID(), 7L, MUNICIPALITY, BALLOT,
                List.of(Selection.of(Position.PRESIDENCIA, 1L), Selection.blank(Position.ALCALDIA)));

        assertThat(ballot.getSelections()).hasSize(2);
        assertThat(ballot.getMunicipalityCode()).isEqualTo(MUNICIPALITY);
    }

    @Test
    void rejectsABallotThatOmitsAPosition() {
        assertThatThrownBy(() -> CastBallot.cast(UUID.randomUUID(), 7L, MUNICIPALITY, BALLOT,
                List.of(Selection.of(Position.PRESIDENCIA, 1L))))
                .isInstanceOf(InvalidBallotException.class).hasMessageContaining("ALCALDIA");
    }

    @Test
    void rejectsTwoSelectionsForTheSamePosition() {
        assertThatThrownBy(() -> CastBallot.cast(UUID.randomUUID(), 7L, MUNICIPALITY, BALLOT,
                List.of(Selection.of(Position.PRESIDENCIA, 1L), Selection.blank(Position.PRESIDENCIA),
                        Selection.blank(Position.ALCALDIA))))
                .isInstanceOf(InvalidBallotException.class).hasMessageContaining("PRESIDENCIA");
    }

    @Test
    void rejectsAnOptionOutsideTheVotersBallotOrUnderAnotherPosition() {
        assertThatThrownBy(() -> CastBallot.cast(UUID.randomUUID(), 7L, MUNICIPALITY, BALLOT,
                List.of(Selection.of(Position.PRESIDENCIA, 2L), Selection.blank(Position.ALCALDIA))))
                .isInstanceOf(InvalidBallotException.class);
        assertThatThrownBy(() -> CastBallot.cast(UUID.randomUUID(), 7L, MUNICIPALITY, BALLOT,
                List.of(Selection.blank(Position.PRESIDENCIA), Selection.of(Position.ALCALDIA, 99L))))
                .isInstanceOf(InvalidBallotException.class);
    }
}
