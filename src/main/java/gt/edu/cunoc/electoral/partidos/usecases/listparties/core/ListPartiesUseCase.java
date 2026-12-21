package gt.edu.cunoc.electoral.partidos.usecases.listparties.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.IElectionLookup;
import gt.edu.cunoc.electoral.partidos.core.RequestAccess;
import gt.edu.cunoc.electoral.partidos.core.port.out.IRequestQueryRepository;
import gt.edu.cunoc.electoral.partidos.core.readmodel.PartyView;
import java.util.List;
import org.springframework.stereotype.Service;

// Caso de uso "listar partidos": el público solo ve aprobados; el personal filtra por cualquier estado
@Service
public class ListPartiesUseCase {
    private final IElectionLookup elections;
    private final IRequestQueryRepository queries;

    public ListPartiesUseCase(IElectionLookup elections, IRequestQueryRepository queries) {
        this.elections = elections;
        this.queries = queries;
    }

    public List<PartyView> execute(ListPartiesQuery query) {
        Long electionId = elections.getByCode(query.electionCode()).id();
        var status = RequestAccess.listableStatus(query.viewer(), query.status());
        return queries.listParties(electionId, status, null, query.page(), query.size());
    }
}
