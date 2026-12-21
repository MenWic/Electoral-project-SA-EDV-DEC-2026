package gt.edu.cunoc.electoral.padron.usecases.getenrollmentreport.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionLookup;
import gt.edu.cunoc.electoral.padron.core.port.out.IEnrollmentQueryRepository;
import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentPage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "reporte del padrón" (admin): totales y listado individual paginado con filtros territoriales
@Service
public class GetEnrollmentReportUseCase {
    private final IElectionLookup elections;
    private final IEnrollmentQueryRepository queries;

    public GetEnrollmentReportUseCase(IElectionLookup elections, IEnrollmentQueryRepository queries) {
        this.elections = elections;
        this.queries = queries;
    }

    @Transactional(readOnly = true)
    public EnrollmentPage execute(GetEnrollmentReportQuery query) {
        Long electionId = elections.getByCode(query.electionCode()).id();
        return queries.search(electionId, query.filter(), query.page(), query.size());
    }
}
