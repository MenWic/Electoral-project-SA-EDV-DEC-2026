package gt.edu.cunoc.electoral.voting.usecases.exportfinalresults.core;

import gt.edu.cunoc.electoral.voting.core.exception.ElectionNotFoundException;
import gt.edu.cunoc.electoral.voting.core.port.out.IElectionCopyRepository;
import gt.edu.cunoc.electoral.voting.core.port.out.IResultsPublicationRepository;
import gt.edu.cunoc.electoral.voting.core.port.out.ITallyRowRepository;
import gt.edu.cunoc.electoral.voting.domain.ElectionCopy;
import gt.edu.cunoc.electoral.voting.domain.ElectionResults;
import gt.edu.cunoc.electoral.voting.usecases.exportfinalresults.core.port.out.IResultsPdfRenderer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "exportar resultados definitivos en PDF": solo con los definitivos publicados
@Service
public class ExportFinalResultsUseCase {
    private final IElectionCopyRepository elections;
    private final IResultsPublicationRepository publications;
    private final ITallyRowRepository rows;
    private final IResultsPdfRenderer renderer;

    public ExportFinalResultsUseCase(IElectionCopyRepository elections, IResultsPublicationRepository publications,
            ITallyRowRepository rows, IResultsPdfRenderer renderer) {
        this.elections = elections;
        this.publications = publications;
        this.rows = rows;
        this.renderer = renderer;
    }

    @Transactional(readOnly = true)
    public byte[] execute(ExportFinalResultsQuery query) {
        ElectionCopy election = elections.findByCode(query.electionCode())
                .orElseThrow(ElectionNotFoundException::new);
        publications.findByElection(election.getElectionId()).requireFinal();
        return renderer.render(election.getCode(), election.getName(),
                ElectionResults.from(rows.rowsOf(election.getElectionId())));
    }
}
