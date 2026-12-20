package gt.edu.cunoc.electoral.padron.usecases.listtableoccupancy.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionLookup;
import gt.edu.cunoc.electoral.padron.core.port.out.IEnrollmentQueryRepository;
import gt.edu.cunoc.electoral.padron.core.readmodel.TableOccupancy;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "mesas disponibles y su ocupación". Existe desde que la elección se programa
// (antes, la capacidad se consulta en la estructura de centros de elections)
@Service
public class ListTableOccupancyUseCase {
    private final IElectionLookup elections;
    private final IEnrollmentQueryRepository queries;

    public ListTableOccupancyUseCase(IElectionLookup elections, IEnrollmentQueryRepository queries) {
        this.elections = elections;
        this.queries = queries;
    }

    @Transactional(readOnly = true)
    public List<TableOccupancy> execute(ListTableOccupancyQuery query) {
        Long electionId = elections.getByCode(query.electionCode()).id();
        return queries.occupancy(electionId, query.municipalityCode());
    }
}
