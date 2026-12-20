package gt.edu.cunoc.electoral.partidos.core.port.out;

import gt.edu.cunoc.electoral.partidos.domain.RequestType;
import gt.edu.cunoc.electoral.partidos.domain.ReviewRecord;
import java.util.List;

// Historial de las solicitudes.
public interface IReviewRecordRepository {
    void append(RequestType type, Long id, List<ReviewRecord> records);

    List<ReviewRecord> history(RequestType type, Long id);
}
