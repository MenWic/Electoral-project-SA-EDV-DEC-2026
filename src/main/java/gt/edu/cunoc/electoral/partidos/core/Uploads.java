package gt.edu.cunoc.electoral.partidos.core;

import gt.edu.cunoc.electoral.partidos.core.port.out.IFileStorage;
import gt.edu.cunoc.electoral.partidos.core.port.out.IStoredFileRepository;
import gt.edu.cunoc.electoral.partidos.domain.FileKind;
import gt.edu.cunoc.electoral.partidos.domain.StoredFile;
import gt.edu.cunoc.electoral.shared.errors.InvalidInputException;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

// Compensa las cargas incompletas y retira archivos sustituidos solo tras confirmar la escritura.
@Component
@Slf4j
public class Uploads {
    private final IFileStorage storage;
    private final IStoredFileRepository files;
    private final Clock clock;
    private final TransactionTemplate transactions;

    public Uploads(IFileStorage storage, IStoredFileRepository files, Clock clock, TransactionTemplate transactions) {
        this.storage = storage;
        this.files = files;
        this.clock = clock;
        this.transactions = transactions;
    }

    public record Prepared(StoredFile image, StoredFile legal) { }

    public Prepared prepare(Documents documents, FileKind kind, boolean creating) {
        if (creating && (documents.image() == null || documents.legal() == null)) {
            throw new InvalidInputException("Se requieren una imagen y un PDF.");
        }
        Instant at = clock.instant();
        return new Prepared(documents.image() == null ? null : StoredFile.prepare(kind, documents.image(), at),
                documents.legal() == null ? null : StoredFile.prepare(FileKind.LEGAL_DOCUMENT, documents.legal(), at));
    }

    public SubmissionResult submit(Prepared prepared, Documents documents, Function<Batch, SubmissionResult> save) {
        var batch = new Batch();
        SubmissionResult result;
        try {
            batch.upload(prepared.image(), documents.image());
            batch.upload(prepared.legal(), documents.legal());
            result = transactions.execute(status -> save.apply(batch));
        } catch (RuntimeException failure) {
            batch.uploaded.forEach(this::discard);
            throw failure;
        }
        batch.retired.forEach(this::discard);
        return result;
    }

    private void discard(String key) {
        try {
            storage.delete(key);
        } catch (RuntimeException failure) {
            log.warn("No se pudo retirar un objeto de S3: {}", failure.getClass().getSimpleName());
        }
    }

    // Una instancia por operación para no mezclar las compensaciones entre solicitudes.
    public final class Batch {
        private final List<String> uploaded = new ArrayList<>();
        private final List<String> retired = new ArrayList<>();

        private Batch() { }

        private void upload(StoredFile file, byte[] bytes) {
            if (file != null) {
                uploaded.add(file.objectKey());
                storage.put(file.objectKey(), bytes, file.contentType());
            }
        }

        public Long persist(StoredFile file, Long previous) {
            if (file == null) {
                return previous;
            }
            if (previous != null) {
                retired.add(files.metadata(previous).objectKey());
            }
            return files.save(file).id();
        }
    }
}
