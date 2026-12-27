package gt.edu.cunoc.electoral.voting.usecases.getresults.core;

import gt.edu.cunoc.electoral.voting.core.exception.ElectionNotFoundException;
import gt.edu.cunoc.electoral.voting.core.port.out.IElectionCopyRepository;
import gt.edu.cunoc.electoral.voting.core.port.out.IResultsPublicationRepository;
import gt.edu.cunoc.electoral.voting.core.port.out.ITallyRowRepository;
import gt.edu.cunoc.electoral.voting.domain.ElectionCopy;
import gt.edu.cunoc.electoral.voting.domain.ElectionResults;
import gt.edu.cunoc.electoral.voting.domain.ResultsPublication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "consultar resultados": solo tras publicar los preliminares
// Preliminares y definitivos leen las mismas filas; solo cambia el estado de publicación
@Service
public class GetResultsUseCase {
    private final IElectionCopyRepository elections;
    private final IResultsPublicationRepository publications;
    private final ITallyRowRepository rows;

    public GetResultsUseCase(IElectionCopyRepository elections, IResultsPublicationRepository publications,
            ITallyRowRepository rows) {
        this.elections = elections;
        this.publications = publications;
        this.rows = rows;
    }

    @Transactional(readOnly = true)
    public ResultsReport execute(GetResultsQuery query) {
        ElectionCopy election = elections.findByCode(query.electionCode())
                .orElseThrow(ElectionNotFoundException::new);
        ResultsPublication publication = publications.findByElection(election.getElectionId());
        publication.requirePublished();
        return new ResultsReport(election.getCode(), publication.getStatus().name(),
                ElectionResults.from(rows.rowsOf(election.getElectionId())));
    }
}
