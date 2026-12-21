package gt.edu.cunoc.electoral.partidos.infrastructure.persistence;

import gt.edu.cunoc.electoral.partidos.core.port.out.IReviewRecordRepository;
import gt.edu.cunoc.electoral.partidos.domain.RequestType;
import gt.edu.cunoc.electoral.partidos.domain.ReviewRecord;
import java.util.List;
import org.springframework.stereotype.Component;

// Adaptador de salida: historial de revisión, solo se agregan filas
@Component
class ReviewRecordPersistenceAdapter implements IReviewRecordRepository {
    private final ReviewRecordJpaRepository records;

    ReviewRecordPersistenceAdapter(ReviewRecordJpaRepository records) {
        this.records = records;
    }

    @Override
    public void append(RequestType type, Long requestId, List<ReviewRecord> newRecords) {
        records.saveAll(newRecords.stream()
                .map(record -> ReviewRecordPersistenceMapper.toEntity(type, requestId, record)).toList());
    }

    @Override
    public List<ReviewRecord> history(RequestType type, Long requestId) {
        return records.findByRequestTypeAndRequestIdOrderById(type, requestId).stream()
                .map(ReviewRecordPersistenceMapper::toDomain).toList();
    }
}
