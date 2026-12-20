package gt.edu.cunoc.electoral.padron.usecases.report.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionNotFoundException;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionLookup;
import gt.edu.cunoc.electoral.padron.core.port.out.IEnrollmentQueryRepository;
import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentPage;
import org.springframework.stereotype.Service;

// Caso de uso "reporte del padrón" (admin): totales y listado individual paginado con filtros territoriales.
@Service
public class EnrollmentReportUseCase {
    private final IElectionLookup elections;
    private final IEnrollmentQueryRepository queries;

    public EnrollmentReportUseCase(IElectionLookup elections, IEnrollmentQueryRepository queries) {
        this.elections = elections;
        this.queries = queries;
    }

    public EnrollmentPage execute(EnrollmentReportQuery query) {
        Long electionId = elections.findByCode(query.electionCode()).orElseThrow(ElectionNotFoundException::new).id();
        return queries.search(electionId, query.filter(), query.page(), query.size());
    }
}
