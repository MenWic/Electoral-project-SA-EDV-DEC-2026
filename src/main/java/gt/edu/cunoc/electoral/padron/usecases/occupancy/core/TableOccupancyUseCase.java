package gt.edu.cunoc.electoral.padron.usecases.occupancy.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionNotFoundException;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionLookup;
import gt.edu.cunoc.electoral.padron.core.port.out.IEnrollmentQueryRepository;
import gt.edu.cunoc.electoral.padron.core.readmodel.TableOccupancy;
import java.util.List;
import org.springframework.stereotype.Service;

// Caso de uso "mesas disponibles y su ocupación". Existe desde que la elección se programa
// (antes, la capacidad se consulta en la estructura de centros de elections).
@Service
public class TableOccupancyUseCase {
    private final IElectionLookup elections;
    private final IEnrollmentQueryRepository queries;

    public TableOccupancyUseCase(IElectionLookup elections, IEnrollmentQueryRepository queries) {
        this.elections = elections;
        this.queries = queries;
    }

    public List<TableOccupancy> execute(TableOccupancyQuery query) {
        Long electionId = elections.findByCode(query.electionCode()).orElseThrow(ElectionNotFoundException::new).id();
        return queries.occupancy(electionId, query.municipalityCode());
    }
}
