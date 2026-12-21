package gt.edu.cunoc.electoral.partidos.infrastructure.persistence;

import gt.edu.cunoc.electoral.partidos.core.exception.RequestNotFoundException;
import gt.edu.cunoc.electoral.partidos.core.port.out.IStoredFileRepository;
import gt.edu.cunoc.electoral.partidos.domain.StoredFile;
import org.springframework.stereotype.Component;

// Adaptador de salida: metadatos de los archivos guardados en S3
@Component
class StoredFilePersistenceAdapter implements IStoredFileRepository {
    private final StoredFileJpaRepository files;

    StoredFilePersistenceAdapter(StoredFileJpaRepository files) {
        this.files = files;
    }

    @Override
    public StoredFile metadata(Long id) {
        return files.findById(id).map(StoredFilePersistenceMapper::toDomain)
                .orElseThrow(RequestNotFoundException::new);
    }

    @Override
    public StoredFile save(StoredFile file) {
        return StoredFilePersistenceMapper.toDomain(files.save(StoredFilePersistenceMapper.toEntity(file)));
    }
}
