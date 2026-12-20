package gt.edu.cunoc.electoral.partidos.core;

import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.CitizenRecord;
import gt.edu.cunoc.electoral.civilregistry.core.moduleapi.ICitizenRegistry;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionSummary;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionGuard;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionLookup;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IVotingStructureLookup;
import gt.edu.cunoc.electoral.partidos.core.exception.IneligibleException;
import gt.edu.cunoc.electoral.partidos.core.port.out.ICandidacyRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IFileStorage;
import gt.edu.cunoc.electoral.partidos.core.port.out.IPartyRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IRequestQueries;
import gt.edu.cunoc.electoral.partidos.core.port.out.IReviewRecordRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IStoredFileRepository;
import gt.edu.cunoc.electoral.partidos.domain.Decision;
import gt.edu.cunoc.electoral.partidos.domain.Party;
import gt.edu.cunoc.electoral.partidos.domain.Position;
import gt.edu.cunoc.electoral.partidos.domain.ReviewProcess;
import gt.edu.cunoc.electoral.partidos.domain.ReviewStatus;
import gt.edu.cunoc.electoral.partidos.usecases.correctparty.core.CorrectPartyCommand;
import gt.edu.cunoc.electoral.partidos.usecases.correctparty.core.CorrectPartyUseCase;
import gt.edu.cunoc.electoral.partidos.usecases.registerparty.core.RegisterPartyCommand;
import gt.edu.cunoc.electoral.partidos.usecases.registerparty.core.RegisterPartyUseCase;
import gt.edu.cunoc.electoral.partidos.usecases.reviewparty.core.ReviewPartyCommand;
import gt.edu.cunoc.electoral.partidos.usecases.reviewparty.core.ReviewPartyUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

// Verifica los casos de uso con transacciones en memoria y puertos simulados.
class SubmissionUseCaseTests {
    private final Actor owner = new Actor(7L, "CITIZEN", "1234567890101");
    private final Clock clock = Clock.systemUTC();
    private final IPartyRepository parties = mock(IPartyRepository.class);
    private final IElectionGuard guard = mock(IElectionGuard.class);
    private final IReviewRecordRepository records = mock(IReviewRecordRepository.class);
    private final ICitizenRegistry registry = mock(ICitizenRegistry.class);
    private final IFileStorage storage = mock(IFileStorage.class);
    private final PartyFields fields = new PartyFields("Sur", "S", "55551111");
    private final Documents files = new Documents(new byte[]{-1, -40, -1}, new byte[]{37, 80, 68, 70});
    private final ElectionSummary election = new ElectionSummary(1L, "GT", "General", "CONFIGURACION",
            Instant.EPOCH, Instant.parse("2027-06-20T14:00:00Z"), null, null);

    private Submissions submissions() {
        var lookup = mock(IElectionLookup.class);
        when(lookup.findByCode("GT")).thenReturn(Optional.of(election));
        when(lookup.findById(1L)).thenReturn(Optional.of(election));
        var tx = new TransactionTemplate() {
            @Override
            public <T> T execute(TransactionCallback<T> action) {
                return action.doInTransaction(new SimpleTransactionStatus());
            }
        };
        var metadata = mock(IStoredFileRepository.class);
        when(metadata.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        return new Submissions(lookup, guard, mock(IVotingStructureLookup.class), registry, parties,
                mock(ICandidacyRepository.class), records, mock(IRequestQueries.class),
                new Uploads(storage, metadata, clock, tx), clock);
    }

    private Party party(ReviewStatus status) {
        return new Party(2L, 1L, "Sur", "S", "55551111", owner.accountId(), owner.cui(),
                3L, 4L, new ReviewProcess(status));
    }

    @Test
    void registersReviewsAndResubmits() {
        var service = submissions();
        when(parties.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var created = new RegisterPartyUseCase(service).execute(new RegisterPartyCommand("GT", owner, fields, files));
        assertEquals(ReviewStatus.PENDIENTE, created.status());
        when(parties.partyElection(2L)).thenReturn(1L);
        when(parties.lock(2L)).thenReturn(party(ReviewStatus.PENDIENTE), party(ReviewStatus.OBSERVADO));
        var review = new ReviewService(parties, mock(ICandidacyRepository.class), records, guard, event -> {}, clock);
        var observed = new ReviewPartyUseCase(review).execute(new ReviewPartyCommand(2L, Decision.OBSERVE, "Dato", 9L));
        assertEquals(ReviewStatus.OBSERVADO, observed.status());
        when(parties.get(2L)).thenReturn(party(ReviewStatus.OBSERVADO));
        var corrected = new CorrectPartyUseCase(service).execute(
                new CorrectPartyCommand(2L, owner, fields, new Documents(null, null)));
        assertEquals(ReviewStatus.PENDIENTE, corrected.status());
        verify(storage, times(2)).put(any(), any(), any());
    }

    @Test
    void requiresApprovedPartyBeforeRegistryCall() {
        when(parties.active(1L, 7L)).thenReturn(Optional.of(party(ReviewStatus.PENDIENTE)));
        var input = new CandidateFields(owner.cui(), Position.PRESIDENCIA, null);
        assertThrows(IneligibleException.class, () -> submissions().candidate("GT", null, owner, input, files));
        verifyNoInteractions(registry, storage);
    }

    @Test
    void forbidsRepresentativeAsCandidate() {
        when(parties.active(1L, 7L)).thenReturn(Optional.of(party(ReviewStatus.APROBADO)));
        when(registry.findByCui(owner.cui())).thenReturn(Optional.of(new CitizenRecord(owner.cui(),
                "Ana", "Sur", LocalDate.of(1990, 1, 1), "01", "0101", true)));
        var input = new CandidateFields(owner.cui(), Position.PRESIDENCIA, null);
        assertThrows(IneligibleException.class, () -> submissions().candidate("GT", null, owner, input, files));
        verifyNoInteractions(storage);
    }

    @Test
    void compensatesBothObjectsOnWriteFailure() {
        when(parties.save(any())).thenThrow(new IllegalStateException("Conflicto"));
        assertThrows(IllegalStateException.class, () -> submissions().party("GT", null, owner, fields, files));
        verify(storage, times(2)).delete(any());
    }
}
