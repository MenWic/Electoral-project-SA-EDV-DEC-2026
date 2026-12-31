package gt.edu.cunoc.electoral.elections.usecases.removevotingtable.core;

import gt.edu.cunoc.electoral.elections.core.StructureChangeGuard;
import gt.edu.cunoc.electoral.elections.core.exception.VotingCenterNotFoundException;
import gt.edu.cunoc.electoral.elections.core.exception.VotingTableNotFoundException;
import gt.edu.cunoc.electoral.elections.core.port.out.IVotingCenterRepository;
import gt.edu.cunoc.electoral.elections.core.port.out.IVotingTableRepository;
import gt.edu.cunoc.electoral.elections.domain.Election;
import gt.edu.cunoc.electoral.elections.domain.VotingCenter;
import gt.edu.cunoc.electoral.elections.domain.VotingTable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "eliminar mesa", solo en CONFIGURACION
@Service
public class RemoveVotingTableUseCase {
    private final IVotingCenterRepository centers;
    private final IVotingTableRepository tables;
    private final StructureChangeGuard structure;

    public RemoveVotingTableUseCase(IVotingCenterRepository centers, IVotingTableRepository tables,
            StructureChangeGuard structure) {
        this.centers = centers;
        this.tables = tables;
        this.structure = structure;
    }

    @Transactional
    public void execute(RemoveVotingTableCommand command) {
        Election election = structure.lockForStructureChange(command.electionCode());
        VotingCenter center = centers.findByCode(election.getId(), command.centerCode())
                .orElseThrow(VotingCenterNotFoundException::new);
        VotingTable table = tables.findByCode(center.getId(), command.tableCode())
                .orElseThrow(VotingTableNotFoundException::new);
        tables.delete(table);
    }
}
