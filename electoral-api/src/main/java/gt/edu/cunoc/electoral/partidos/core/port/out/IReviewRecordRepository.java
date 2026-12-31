package gt.edu.cunoc.electoral.partidos.core.port.out;

import gt.edu.cunoc.electoral.partidos.domain.RequestType;
import gt.edu.cunoc.electoral.partidos.domain.ReviewRecord;
import java.util.Collection;
import java.util.List;
import java.util.Map;

// Historial de las solicitudes
public interface IReviewRecordRepository {
    void append(RequestType type, Long id, List<ReviewRecord> records);

    List<ReviewRecord> history(RequestType type, Long id);

    // Historial de varias solicitudes en una sola consulta; la que no tiene movimientos no aparece
    Map<Long, List<ReviewRecord>> histories(RequestType type, Collection<Long> ids);
}
