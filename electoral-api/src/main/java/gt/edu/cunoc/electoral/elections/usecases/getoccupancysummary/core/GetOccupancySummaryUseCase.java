package gt.edu.cunoc.electoral.elections.usecases.getoccupancysummary.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionNotFoundException;
import gt.edu.cunoc.electoral.elections.core.port.out.IElectionRepository;
import gt.edu.cunoc.electoral.elections.core.port.out.ITableOccupancyQueryRepository;
import gt.edu.cunoc.electoral.elections.core.readmodel.OccupancySummary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "consultar la ocupación": lugares totales y ocupados para el reporte del padrón
@Service
public class GetOccupancySummaryUseCase {
    private final IElectionRepository elections;
    private final ITableOccupancyQueryRepository occupancy;

    public GetOccupancySummaryUseCase(IElectionRepository elections, ITableOccupancyQueryRepository occupancy) {
        this.elections = elections;
        this.occupancy = occupancy;
    }

    @Transactional(readOnly = true)
    public OccupancySummary execute(GetOccupancySummaryQuery query) {
        elections.findById(query.electionId()).orElseThrow(ElectionNotFoundException::new);
        return occupancy.summaryOf(query.electionId(), query.filter());
    }
}
