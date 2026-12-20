package gt.edu.cunoc.electoral.partidos.infrastructure.persistence;

import gt.edu.cunoc.electoral.partidos.domain.StoredFile;

// Traduce la fila sin trasladar dependencias de JPA al dominio.
final class StoredFilePersistenceMapper {
    private StoredFilePersistenceMapper() { }

    static StoredFileJpaEntity toEntity(StoredFile item) {
        return new StoredFileJpaEntity(item.id(), item.objectKey(), item.kind(), item.contentType(),
                item.sizeBytes(), item.createdAt());
    }

    static StoredFile toDomain(StoredFileJpaEntity row) {
        return new StoredFile(row.getId(), row.getObjectKey(), row.getKind(), row.getContentType(),
                row.getSizeBytes(), row.getCreatedAt());
    }
}
