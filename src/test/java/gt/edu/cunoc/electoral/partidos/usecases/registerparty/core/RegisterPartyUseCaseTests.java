package gt.edu.cunoc.electoral.partidos.usecases.registerparty.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionSummary;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionGuard;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionLookup;
import gt.edu.cunoc.electoral.partidos.core.RequestFiles;
import gt.edu.cunoc.electoral.partidos.core.exception.DuplicateRequestException;
import gt.edu.cunoc.electoral.partidos.core.port.out.IFileStorage;
import gt.edu.cunoc.electoral.partidos.core.port.out.IPartyRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IRequestQueryRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IReviewRecordRepository;
import gt.edu.cunoc.electoral.partidos.core.port.out.IStoredFileRepository;
import gt.edu.cunoc.electoral.partidos.domain.ReviewStatus;
import gt.edu.cunoc.electoral.shared.security.Actor;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

// Inscribir partido: queda PENDIENTE y, si falla la escritura, se borran los archivos subidos
class RegisterPartyUseCaseTests {
    private static final byte[] JPEG = {(byte) 0xff, (byte) 0xd8, (byte) 0xff};
    private static final byte[] PDF = {0x25, 0x50, 0x44, 0x46};

    private final IPartyRepository parties = mock(IPartyRepository.class);
    private final IRequestQueryRepository queries = mock(IRequestQueryRepository.class);
    private final IFileStorage storage = mock(IFileStorage.class);
    private final Actor citizen = new Actor(7L, "CITIZEN", "1234567890101");
    private RegisterPartyUseCase useCase;

    @BeforeEach
    void setUp() {
        var elections = mock(IElectionLookup.class);
        when(elections.getByCode("GT-2027")).thenReturn(new ElectionSummary(1L, "GT-2027", "General",
                "CONFIGURACION", null, Instant.parse("2027-06-20T14:00:00Z"), null, null));
        var metadata = mock(IStoredFileRepository.class);
        when(metadata.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var clock = Clock.fixed(Instant.parse("2027-01-10T15:00:00Z"), ZoneOffset.UTC);
        var files = new RequestFiles(storage, metadata, new RunningTransaction(), clock);
        useCase = new RegisterPartyUseCase(elections, mock(IElectionGuard.class), parties, queries,
                mock(IReviewRecordRepository.class), files, clock);
    }

    @Test
    void registersPartyAsPending() {
        when(parties.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var result = useCase.execute(command());

        assertThat(result.status()).isEqualTo(ReviewStatus.PENDIENTE);
        verify(storage, times(2)).put(any(), any(), any());
    }

    @Test
    void rejectsTakenNameBeforeUploading() {
        when(queries.isPartyTaken(1L, null, "Sur", "S", 7L)).thenReturn(true);

        assertThatThrownBy(() -> useCase.execute(command())).isInstanceOf(DuplicateRequestException.class);
        verifyNoInteractions(storage);
    }

    @Test
    void deletesUploadedFilesWhenSavingFails() {
        when(parties.save(any())).thenThrow(new IllegalStateException("fallo de escritura"));

        assertThatThrownBy(() -> useCase.execute(command())).isInstanceOf(IllegalStateException.class);
        verify(storage, times(2)).delete(any());
    }

    private RegisterPartyCommand command() {
        return new RegisterPartyCommand("GT-2027", citizen, "Sur", "S", "55551111", JPEG, PDF);
    }

    // Ejecuta el callback sin base de datos
    private static final class RunningTransaction extends TransactionTemplate {
        @Override
        public <T> T execute(TransactionCallback<T> action) {
            return action.doInTransaction(new SimpleTransactionStatus());
        }
    }
}
