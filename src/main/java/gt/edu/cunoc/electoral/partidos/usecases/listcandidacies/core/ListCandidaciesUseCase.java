package gt.edu.cunoc.electoral.partidos.usecases.listcandidacies.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionLookup;
import gt.edu.cunoc.electoral.partidos.core.RequestAccess;
import gt.edu.cunoc.electoral.partidos.core.port.out.IRequestQueryRepository;
import gt.edu.cunoc.electoral.partidos.core.readmodel.CandidacyView;
import java.util.List;
import org.springframework.stereotype.Service;

// Caso de uso "listar candidaturas" por cargo y municipio; el público solo ve aprobadas
@Service
public class ListCandidaciesUseCase {
    private final IElectionLookup elections;
    private final IRequestQueryRepository queries;

    public ListCandidaciesUseCase(IElectionLookup elections, IRequestQueryRepository queries) {
        this.elections = elections;
        this.queries = queries;
    }

    public List<CandidacyView> execute(ListCandidaciesQuery query) {
        Long electionId = elections.getByCode(query.electionCode()).id();
        var status = RequestAccess.listableStatus(query.viewer(), query.status());
        return queries.listCandidacies(electionId, status, null, query.position(), query.municipalityCode(),
                query.page(), query.size());
    }
}
