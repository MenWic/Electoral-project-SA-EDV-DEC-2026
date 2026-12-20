package gt.edu.cunoc.electoral.partidos.domain;

import gt.edu.cunoc.electoral.partidos.core.exception.IneligibleException;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Pruebas de las reglas del dominio.
class CandidacyTests {
    @Test
    void rejectsRepresentativeAndPendingParty() {
        Party party = Party.register(1L, "Partido", "ABC", "12345678", 5L, "1111111110101", 1L, 2L, Instant.EPOCH);
        var birth = LocalDate.of(1990, 1, 1);
        var starts = Instant.parse("2030-06-01T12:00:00Z");
        assertThrows(IneligibleException.class, () -> Candidacy.validate(party, Position.PRESIDENCIA,
                null, "2222222220101", true, birth, starts));
        party.review().approve(7L, Instant.EPOCH);
        assertThrows(IneligibleException.class, () -> Candidacy.validate(party, Position.PRESIDENCIA,
                null, party.representativeCui(), true, birth, starts));
        assertThrows(IneligibleException.class, () -> Candidacy.validate(party, Position.PRESIDENCIA,
                "0101", "2222222220101", true, birth, starts));
        assertThrows(IneligibleException.class, () -> Candidacy.validate(party, Position.ALCALDIA,
                null, "2222222220101", true, birth, starts));
    }
}
