package gt.edu.cunoc.electoral.elections.usecases.listtableoccupancy.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionLookup;
import gt.edu.cunoc.electoral.elections.core.port.out.ITableOccupancyQueryRepository;
import gt.edu.cunoc.electoral.elections.core.readmodel.TablePlacement;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "mesas disponibles y su ocupación". Existe desde que la elección se programa
// (antes, la capacidad se consulta en la estructura de centros de elections)
@Service
public class ListTableOccupancyUseCase {
    private final IElectionLookup elections;
    private final ITableOccupancyQueryRepository occupancy;

    public ListTableOccupancyUseCase(IElectionLookup elections, ITableOccupancyQueryRepository occupancy) {
        this.elections = elections;
        this.occupancy = occupancy;
    }

    @Transactional(readOnly = true)
    public List<TablePlacement> execute(ListTableOccupancyQuery query) {
        Long electionId = elections.getByCode(query.electionCode()).id();
        return occupancy.tablesIn(electionId, query.municipalityCode());
    }
}
