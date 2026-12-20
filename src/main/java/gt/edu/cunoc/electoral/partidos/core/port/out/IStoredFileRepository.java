package gt.edu.cunoc.electoral.partidos.core.port.out;

import gt.edu.cunoc.electoral.partidos.domain.StoredFile;

// Metadatos persistentes de documentos e imágenes.
public interface IStoredFileRepository {
    StoredFile metadata(Long id);

    StoredFile save(StoredFile file);
}
