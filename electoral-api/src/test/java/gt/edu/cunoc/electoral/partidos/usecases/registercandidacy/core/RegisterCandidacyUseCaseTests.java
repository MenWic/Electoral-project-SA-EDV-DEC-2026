package gt.edu.cunoc.electoral.partidos.usecases.registercandidacy.core;

import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.CitizenRecord;
import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.ICitizenRegistry;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionSummary;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionGuard;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionLookup;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IVotingStructureLookup;
import gt.edu.cunoc.electoral.partidos.core.RequestFiles;
import gt.edu.cunoc.electoral.partidos.core.port.out.ICandidacyRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IPartyRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IRequestQueryRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IReviewRecordRepository;
import gt.edu.cunoc.electoral.partidos.domain.IneligibleException;
import gt.edu.cunoc.electoral.partidos.domain.Party;
import gt.edu.cunoc.electoral.partidos.domain.Position;
import gt.edu.cunoc.electoral.partidos.domain.ReviewProcess;
import gt.edu.cunoc.electoral.partidos.domain.ReviewStatus;
import gt.edu.cunoc.electoral.shared.security.Actor;
import gt.edu.cunoc.electoral.shared.values.Cui;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

// Postular candidato: las reglas del partido y del candidato se revisan antes de subir archivos
class RegisterCandidacyUseCaseTests {
    private static final byte[] JPEG = {(byte) 0xff, (byte) 0xd8, (byte) 0xff};
    private static final byte[] PDF = {0x25, 0x50, 0x44, 0x46};

    private final IPartyRepository parties = mock(IPartyRepository.class);
    private final ICitizenRegistry registry = mock(ICitizenRegistry.class);
    private final RequestFiles files = mock(RequestFiles.class);
    private final Actor representative = new Actor(7L, "CITIZEN", "1234567890101");
    private RegisterCandidacyUseCase useCase;

    @BeforeEach
    void setUp() {
        var elections = mock(IElectionLookup.class);
        when(elections.getByCode("GT-2027")).thenReturn(new ElectionSummary(1L, "GT-2027",
                Instant.parse("2027-06-20T14:00:00Z")));
        useCase = new RegisterCandidacyUseCase(elections, mock(IElectionGuard.class),
                mock(IVotingStructureLookup.class), registry, parties, mock(ICandidacyRepository.class),
                mock(IRequestQueryRepository.class), mock(IReviewRecordRepository.class), files, Clock.systemUTC());
    }

    @Test
    void requiresApprovedPartyBeforeCallingRenap() {
        when(parties.findActiveByRepresentative(1L, 7L)).thenReturn(Optional.of(party(ReviewStatus.PENDIENTE)));

        assertThatThrownBy(() -> useCase.execute(command("2222222220101")))
                .isInstanceOf(IneligibleException.class);
        verifyNoInteractions(registry);
    }

    @Test
    void rejectsRepresentativeAsCandidate() {
        when(parties.findActiveByRepresentative(1L, 7L)).thenReturn(Optional.of(party(ReviewStatus.APROBADO)));
        when(registry.findByCui(representative.cui())).thenReturn(Optional.of(new CitizenRecord(
                representative.cui(), "Ana", "Sur", LocalDate.of(1990, 1, 1), "01", "0101", true)));

        assertThatThrownBy(() -> useCase.execute(command(representative.cui())))
                .isInstanceOf(IneligibleException.class).hasMessageContaining("representante");
    }

    private Party party(ReviewStatus status) {
        return new Party(2L, 1L, "Sur", "S", "55551111", 7L, new Cui(representative.cui()), 3L, 4L,
                new ReviewProcess(status));
    }

    private RegisterCandidacyCommand command(String candidateCui) {
        return new RegisterCandidacyCommand("GT-2027", representative, candidateCui, Position.PRESIDENCIA, null,
                JPEG, PDF);
    }
}
