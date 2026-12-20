package gt.edu.cunoc.electoral.partidos.core;

import gt.edu.cunoc.electoral.partidos.core.exception.RequestNotFoundException;
import gt.edu.cunoc.electoral.partidos.core.port.out.IFileStorage;
import gt.edu.cunoc.electoral.partidos.core.port.out.IStoredFileRepository;
import gt.edu.cunoc.electoral.partidos.core.readmodel.FileContent;
import gt.edu.cunoc.electoral.partidos.domain.FileKind;
import gt.edu.cunoc.electoral.partidos.domain.StoredFile;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

// Archivos de las solicitudes: se suben a S3 antes de la transacción y se borran si la escritura falla
@Component
@Slf4j
public class RequestFiles {
    private final IFileStorage storage;
    private final IStoredFileRepository files;
    private final TransactionTemplate transactions;
    private final Clock clock;

    public RequestFiles(IFileStorage storage, IStoredFileRepository files, TransactionTemplate transactions,
            Clock clock) {
        this.storage = storage;
        this.files = files;
        this.transactions = transactions;
        this.clock = clock;
    }

    // Archivo ya validado (tipo real y tamaño) que todavía no se ha subido
    public record NewFile(StoredFile metadata, byte[] bytes) { }

    public NewFile prepare(FileKind kind, byte[] bytes) {
        if (bytes == null) {
            return null;
        }
        return new NewFile(StoredFile.prepare(kind, bytes, clock.instant()), bytes);
    }

    // Un NewFile en null (corrección sin archivo nuevo) no se sube
    public <T> T uploadThenSave(List<NewFile> newFiles, Function<Uploaded, T> saveInTransaction) {
        var uploaded = new Uploaded();
        T result;
        try {
            newFiles.forEach(uploaded::upload);
            result = transactions.execute(status -> saveInTransaction.apply(uploaded));
        } catch (RuntimeException failure) {
            uploaded.keys.forEach(this::deleteQuietly);
            throw failure;
        }
        uploaded.replacedKeys.forEach(this::deleteQuietly);
        return result;
    }

    public FileContent download(Long fileId, FileKind expectedKind) {
        StoredFile metadata = files.metadata(fileId);
        if (metadata.kind() != expectedKind) {
            throw new RequestNotFoundException();
        }
        return new FileContent(storage.get(metadata.objectKey()), metadata.contentType());
    }

    private void deleteQuietly(String key) {
        try {
            storage.delete(key);
        } catch (RuntimeException failure) {
            log.warn("No se pudo borrar un objeto de S3: {}", failure.getClass().getSimpleName());
        }
    }

    // Lo subido en una operación: guarda los metadatos y recuerda qué borrar al terminar
    public final class Uploaded {
        private final List<String> keys = new ArrayList<>();
        private final List<String> replacedKeys = new ArrayList<>();

        private Uploaded() { }

        private void upload(NewFile file) {
            if (file == null) {
                return;
            }
            keys.add(file.metadata().objectKey());
            storage.put(file.metadata().objectKey(), file.bytes(), file.metadata().contentType());
        }

        public Long save(NewFile file) {
            return files.save(file.metadata()).id();
        }

        // Sin archivo nuevo se conserva el actual; con uno nuevo, el anterior se borra al confirmar
        public Long replace(NewFile file, Long currentFileId) {
            if (file == null) {
                return currentFileId;
            }
            replacedKeys.add(files.metadata(currentFileId).objectKey());
            return save(file);
        }
    }
}
