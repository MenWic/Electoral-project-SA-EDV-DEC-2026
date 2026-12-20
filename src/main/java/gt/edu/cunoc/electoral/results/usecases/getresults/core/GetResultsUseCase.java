package gt.edu.cunoc.electoral.results.usecases.getresults.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionOperation;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionSummary;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionGuard;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionLookup;
import gt.edu.cunoc.electoral.results.core.Scrutiny;
import gt.edu.cunoc.electoral.results.core.port.out.ITallyRowRepository;
import gt.edu.cunoc.electoral.results.domain.ElectionResults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "consultar resultados": solo tras publicar los preliminares (lo decide el guard de elections)
// Preliminares y definitivos leen las mismas filas; solo cambia el estado de publicación
@Service
public class GetResultsUseCase {
    private final IElectionLookup elections;
    private final IElectionGuard guard;
    private final Scrutiny scrutiny;
    private final ITallyRowRepository rows;

    public GetResultsUseCase(IElectionLookup elections, IElectionGuard guard, Scrutiny scrutiny,
            ITallyRowRepository rows) {
        this.elections = elections;
        this.guard = guard;
        this.scrutiny = scrutiny;
        this.rows = rows;
    }

    // Escribe solo si la consolidación al cierre se perdió
    @Transactional
    public ResultsReport execute(GetResultsQuery query) {
        ElectionSummary election = elections.getByCode(query.electionCode());
        guard.check(election.id(), ElectionOperation.VIEW_RESULTS);
        scrutiny.ensureConsolidated(election.id());
        return new ResultsReport(election.code(), election.resultsPublication().name(),
                ElectionResults.from(rows.rowsOf(election.id())));
    }
}
