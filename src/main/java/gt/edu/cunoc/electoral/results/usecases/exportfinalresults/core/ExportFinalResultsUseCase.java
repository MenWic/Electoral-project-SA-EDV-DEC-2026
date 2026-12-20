package gt.edu.cunoc.electoral.results.usecases.exportfinalresults.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionOperation;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionSummary;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionGuard;
import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionLookup;
import gt.edu.cunoc.electoral.results.core.Scrutiny;
import gt.edu.cunoc.electoral.results.core.port.out.ITallyRowRepository;
import gt.edu.cunoc.electoral.results.domain.ElectionResults;
import gt.edu.cunoc.electoral.results.usecases.exportfinalresults.core.port.out.IResultsPdfRenderer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "exportar resultados definitivos en PDF": solo con la elección PUBLICADA
@Service
public class ExportFinalResultsUseCase {
    private final IElectionLookup elections;
    private final IElectionGuard guard;
    private final Scrutiny scrutiny;
    private final ITallyRowRepository rows;
    private final IResultsPdfRenderer renderer;

    public ExportFinalResultsUseCase(IElectionLookup elections, IElectionGuard guard, Scrutiny scrutiny,
            ITallyRowRepository rows, IResultsPdfRenderer renderer) {
        this.elections = elections;
        this.guard = guard;
        this.scrutiny = scrutiny;
        this.rows = rows;
        this.renderer = renderer;
    }

    @Transactional
    public byte[] execute(ExportFinalResultsQuery query) {
        ElectionSummary election = elections.getByCode(query.electionCode());
        guard.check(election.id(), ElectionOperation.EXPORT_FINAL_RESULTS);
        scrutiny.ensureConsolidated(election.id());
        return renderer.render(election.code(), election.name(), ElectionResults.from(rows.rowsOf(election.id())));
    }
}
