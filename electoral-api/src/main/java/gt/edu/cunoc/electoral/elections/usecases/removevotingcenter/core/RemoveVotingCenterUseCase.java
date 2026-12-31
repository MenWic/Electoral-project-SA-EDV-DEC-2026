package gt.edu.cunoc.electoral.elections.usecases.removevotingcenter.core;

import gt.edu.cunoc.electoral.elections.core.StructureChangeGuard;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ICandidacyFacts;
import gt.edu.cunoc.electoral.elections.core.exception.LastCenterRequiredException;
import gt.edu.cunoc.electoral.elections.core.exception.VotingCenterNotFoundException;
import gt.edu.cunoc.electoral.elections.core.port.out.IVotingCenterRepository;
import gt.edu.cunoc.electoral.elections.domain.Election;
import gt.edu.cunoc.electoral.elections.domain.VotingCenter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "eliminar centro" junto con sus mesas, solo en CONFIGURACION
@Service
public class RemoveVotingCenterUseCase {
    private final ICandidacyFacts facts;
    private final IVotingCenterRepository centers;
    private final StructureChangeGuard structure;

    public RemoveVotingCenterUseCase(ICandidacyFacts facts, IVotingCenterRepository centers,
            StructureChangeGuard structure) {
        this.facts = facts;
        this.centers = centers;
        this.structure = structure;
    }

    @Transactional
    public void execute(RemoveVotingCenterCommand command) {
        Election election = structure.lockForStructureChange(command.electionCode());
        VotingCenter center = centers.findByCode(election.getId(), command.centerCode())
                .orElseThrow(VotingCenterNotFoundException::new);
        String municipality = center.getMunicipalityCode().value();
        if (centers.countInMunicipality(election.getId(), municipality) == 1
                && facts.hasActiveMayorCandidacies(election.getId(), municipality)) {
            throw new LastCenterRequiredException();
        }
        centers.delete(center);
    }
}
