package gt.edu.cunoc.electoral.partidos.infrastructure.persistence;

import gt.edu.cunoc.electoral.partidos.domain.RequestType;
import gt.edu.cunoc.electoral.partidos.domain.ReviewRecord;

// Traduce la fila sin trasladar dependencias de JPA al dominio.
final class ReviewRecordPersistenceMapper {
    private ReviewRecordPersistenceMapper() { }

    static ReviewRecordJpaEntity toEntity(RequestType requestType, Long requestId, ReviewRecord item) {
        return new ReviewRecordJpaEntity(null, requestType, requestId, item.fromStatus(), item.toStatus(),
                item.reason(), item.performedBy(), item.performedAt());
    }

    static ReviewRecord toDomain(ReviewRecordJpaEntity row) {
        return new ReviewRecord(row.getFromStatus(), row.getToStatus(), row.getReason(), row.getPerformedBy(),
                row.getPerformedAt());
    }
}
