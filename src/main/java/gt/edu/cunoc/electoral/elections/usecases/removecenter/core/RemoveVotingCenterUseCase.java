package gt.edu.cunoc.electoral.elections.usecases.removecenter.core;

import gt.edu.cunoc.electoral.elections.core.StructureChangeGuard;
import gt.edu.cunoc.electoral.elections.core.exception.VotingCenterNotFoundException;
import gt.edu.cunoc.electoral.elections.core.port.out.IVotingCenterRepository;
import gt.edu.cunoc.electoral.elections.domain.Election;
import gt.edu.cunoc.electoral.elections.domain.VotingCenter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "eliminar centro" junto con sus mesas, solo en CONFIGURACION.
// La regla de no dejar sin centro a un municipio con alcaldías activas llega con el módulo partidos.
@Service
public class RemoveVotingCenterUseCase {
    private final IVotingCenterRepository centers;
    private final StructureChangeGuard structure;

    public RemoveVotingCenterUseCase(IVotingCenterRepository centers, StructureChangeGuard structure) {
        this.centers = centers;
        this.structure = structure;
    }

    @Transactional
    public void execute(RemoveVotingCenterCommand command) {
        Election election = structure.lockForStructureChange(command.electionCode());
        VotingCenter center = centers.findByCode(election.getId(), command.centerCode())
                .orElseThrow(VotingCenterNotFoundException::new);
        centers.delete(center);
    }
}
