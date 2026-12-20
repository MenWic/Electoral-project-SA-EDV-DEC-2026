package gt.edu.cunoc.electoral.partidos.domain;

import java.time.Instant;
import java.util.UUID;

// Metadatos de un objeto externo.
public record StoredFile(Long id, String objectKey, FileKind kind, String contentType, long sizeBytes, Instant
        createdAt) {
    public static StoredFile prepare(FileKind kind, byte[] bytes, Instant at) {
        String type = kind.detect(bytes);
        String extension = type.equals("image/jpeg") ? "jpg" : type.substring(type.indexOf('/') + 1);
        String key = kind.name() + "/" + UUID.randomUUID() + "." + extension;
        return new StoredFile(null, key, kind, type, bytes.length, at);
    }
}
