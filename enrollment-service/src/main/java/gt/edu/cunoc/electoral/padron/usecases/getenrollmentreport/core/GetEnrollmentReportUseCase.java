package gt.edu.cunoc.electoral.padron.usecases.getenrollmentreport.core;

import gt.edu.cunoc.electoral.padron.core.exception.ElectionNotFoundException;
import gt.edu.cunoc.electoral.padron.core.port.out.IElectionCopyRepository;
import gt.edu.cunoc.electoral.padron.core.port.out.IEnrollmentQueryRepository;
import gt.edu.cunoc.electoral.padron.core.port.out.ITableOccupancy;
import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentPage;
import gt.edu.cunoc.electoral.padron.domain.ElectionCopy;
import org.springframework.stereotype.Service;

// Caso de uso "reporte del padrón" (admin): listado paginado con filtros territoriales y la ocupación de las mesas
// Sin transacción, porque la ocupación se pide a electoral-api
@Service
public class GetEnrollmentReportUseCase {
    private final IElectionCopyRepository elections;
    private final IEnrollmentQueryRepository queries;
    private final ITableOccupancy occupancy;

    public GetEnrollmentReportUseCase(IElectionCopyRepository elections, IEnrollmentQueryRepository queries,
            ITableOccupancy occupancy) {
        this.elections = elections;
        this.queries = queries;
        this.occupancy = occupancy;
    }

    public GetEnrollmentReportResult execute(GetEnrollmentReportQuery query) {
        ElectionCopy election = elections.findByCode(query.electionCode())
                .orElseThrow(ElectionNotFoundException::new);
        EnrollmentPage page = queries.search(election.electionId(), query.filter(), query.page(), query.size());
        return new GetEnrollmentReportResult(page, occupancy.summaryOf(election.electionId(), query.filter()));
    }
}
