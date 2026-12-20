package gt.edu.cunoc.electoral.partidos.infrastructure.persistence;

import gt.edu.cunoc.electoral.partidos.domain.FileKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;

// Fila de stored_files sin lógica de negocio.
@Entity
@Table(name = "stored_files", schema = "partidos")
@Getter
class StoredFileJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "object_key", nullable = false, length = 160)
    private String objectKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false, length = 20)
    private FileKind kind;

    @Column(name = "content_type", nullable = false, length = 64)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected StoredFileJpaEntity() { }

    StoredFileJpaEntity(Long id, String objectKey, FileKind kind, String contentType, long sizeBytes, Instant
                createdAt) {
        this.id = id;
        this.objectKey = objectKey;
        this.kind = kind;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.createdAt = createdAt;
    }
}
