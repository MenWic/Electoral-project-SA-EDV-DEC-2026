package gt.edu.cunoc.electoral.elections.usecases.installvotingtable.core;

import gt.edu.cunoc.electoral.elections.core.StructureChangeGuard;
import gt.edu.cunoc.electoral.elections.core.exception.VotingCenterNotFoundException;
import gt.edu.cunoc.electoral.elections.core.port.out.IVotingCenterRepository;
import gt.edu.cunoc.electoral.elections.core.port.out.IVotingTableRepository;
import gt.edu.cunoc.electoral.elections.domain.Election;
import gt.edu.cunoc.electoral.elections.domain.VotingCenter;
import gt.edu.cunoc.electoral.elections.domain.VotingTable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "crear mesa" en un centro, solo en CONFIGURACION
@Service
public class InstallVotingTableUseCase {
    private final IVotingCenterRepository centers;
    private final IVotingTableRepository tables;
    private final StructureChangeGuard structure;

    public InstallVotingTableUseCase(IVotingCenterRepository centers, IVotingTableRepository tables,
            StructureChangeGuard structure) {
        this.centers = centers;
        this.tables = tables;
        this.structure = structure;
    }

    @Transactional
    public InstallVotingTableResult execute(InstallVotingTableCommand command) {
        Election election = structure.lockForStructureChange(command.electionCode());
        VotingCenter center = centers.findByCode(election.getId(), command.centerCode())
                .orElseThrow(VotingCenterNotFoundException::new);
        VotingTable saved = tables.save(VotingTable.install(center.getId(),
                command.code(), command.capacity()));
        return new InstallVotingTableResult(center.getCode(), saved.getCode(), saved.getCapacity());
    }
}
