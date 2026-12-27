package gt.edu.cunoc.electoral.elections.usecases.listvotingstructure.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionNotFoundException;
import gt.edu.cunoc.electoral.elections.core.port.out.IElectionRepository;
import gt.edu.cunoc.electoral.elections.core.port.out.IVotingStructureQueryRepository;
import gt.edu.cunoc.electoral.elections.core.readmodel.CenterStructure;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "consultar centros y mesas" con la capacidad de cada centro (suma de sus mesas)
// La ocupación de cada mesa la informa ListTableOccupancyUseCase, desde que la elección se programa
@Service
public class ListVotingStructureUseCase {
    private final IElectionRepository elections;
    private final IVotingStructureQueryRepository structure;

    public ListVotingStructureUseCase(IElectionRepository elections, IVotingStructureQueryRepository structure) {
        this.elections = elections;
        this.structure = structure;
    }

    @Transactional(readOnly = true)
    public List<CenterStructure> execute(ListVotingStructureQuery query) {
        Long electionId = elections.findByCode(query.electionCode())
                .orElseThrow(ElectionNotFoundException::new).getId();
        return structure.structureOf(electionId);
    }
}
