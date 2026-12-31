package gt.edu.cunoc.electoral.partidos.domain;

import gt.edu.cunoc.electoral.shared.values.Cui;
import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Reglas de elegibilidad de una candidatura
class CandidacyTests {
    private static final Instant ELECTION_DAY = Instant.parse("2030-06-01T12:00:00Z");
    private final Candidate adult = new Candidate(new Cui("2222222220101"), "Ana Pérez",
            LocalDate.of(1990, 1, 1), true);

    private Party approvedParty() {
        Party party = Party.register(1L, "Partido", "ABC", "12345678", 5L, new Cui("1111111110101"),
                1L, 2L, Instant.EPOCH);
        party.review().approve(7L, Instant.EPOCH);
        return party;
    }

    @Test
    void rejectsPartyThatIsNotApproved() {
        Party pending = Party.register(1L, "Partido", "ABC", "12345678", 5L, new Cui("1111111110101"),
                1L, 2L, Instant.EPOCH);

        assertThatThrownBy(() -> Candidacy.validate(pending, Position.PRESIDENCIA, null, adult, ELECTION_DAY))
                .isInstanceOf(IneligibleException.class).hasMessageContaining("partido aprobado");
    }

    @Test
    void rejectsRepresentativeAsCandidate() {
        Party party = approvedParty();
        var representative = new Candidate(party.representativeCui(), "Rep", LocalDate.of(1980, 1, 1), true);

        assertThatThrownBy(() -> Candidacy.validate(party, Position.PRESIDENCIA, null, representative, ELECTION_DAY))
                .isInstanceOf(IneligibleException.class).hasMessageContaining("representante");
    }

    @Test
    void requiresMunicipalityOnlyForMayor() {
        Party party = approvedParty();

        assertThatThrownBy(() -> Candidacy.validate(party, Position.ALCALDIA, null, adult, ELECTION_DAY))
                .isInstanceOf(IneligibleException.class);
        assertThatThrownBy(() -> Candidacy.validate(party, Position.PRESIDENCIA, new MunicipalityCode("0101"), adult,
                ELECTION_DAY))
                .isInstanceOf(IneligibleException.class);
    }

    @Test
    void rejectsCandidateUnder18OnElectionDay() {
        var minor = new Candidate(new Cui("3333333330101"), "Luis", LocalDate.of(2012, 6, 2), true);

        assertThatThrownBy(() -> Candidacy.validate(approvedParty(), Position.PRESIDENCIA, null, minor, ELECTION_DAY))
                .isInstanceOf(IneligibleException.class).hasMessageContaining("mayor de edad");
    }
}
