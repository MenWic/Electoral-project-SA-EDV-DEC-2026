package gt.edu.cunoc.electoral.elections.core.port.out;

import gt.edu.cunoc.electoral.elections.core.readmodel.OccupancyFilter;
import gt.edu.cunoc.electoral.elections.core.readmodel.OccupancySummary;
import gt.edu.cunoc.electoral.elections.core.readmodel.TablePlacement;
import java.util.List;
import java.util.Optional;

// Lecturas de las mesas con sus lugares, sin bloquear ni reconstruir agregados
public interface ITableOccupancyQueryRepository {

    // municipalityCode null = todos
    List<TablePlacement> tablesIn(Long electionId, String municipalityCode);

    Optional<TablePlacement> findTable(Long tableId);

    OccupancySummary summaryOf(Long electionId, OccupancyFilter filter);
}
