package gt.edu.cunoc.electoral.elections.usecases.updatevotingcenter.core;

import gt.edu.cunoc.electoral.elections.core.StructureChangeGuard;
import gt.edu.cunoc.electoral.elections.core.moduleapi.ICandidacyFacts;
import gt.edu.cunoc.electoral.elections.core.exception.LastCenterRequiredException;
import gt.edu.cunoc.electoral.elections.core.TerritoryVerifier;
import gt.edu.cunoc.electoral.elections.core.exception.VotingCenterNotFoundException;
import gt.edu.cunoc.electoral.elections.core.port.out.IVotingCenterRepository;
import gt.edu.cunoc.electoral.elections.domain.Election;
import gt.edu.cunoc.electoral.elections.domain.VotingCenter;
import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

// Caso de uso "modificar centro": datos y municipio, solo en CONFIGURACION
@Service
public class UpdateVotingCenterUseCase {
    private final ICandidacyFacts facts;
    private final IVotingCenterRepository centers;
    private final StructureChangeGuard structure;
    private final TerritoryVerifier territories;
    private final TransactionTemplate transactions;

    public UpdateVotingCenterUseCase(ICandidacyFacts facts, IVotingCenterRepository centers,
            StructureChangeGuard structure,
            TerritoryVerifier territories, TransactionTemplate transactions) {
        this.facts = facts;
        this.centers = centers;
        this.structure = structure;
        this.territories = territories;
        this.transactions = transactions;
    }

    public UpdateVotingCenterResult execute(UpdateVotingCenterCommand command) {
        structure.check(command.electionCode());
        territories.verify(command.departmentCode(), command.municipalityCode());
        return transactions.execute(status -> {
            Election election = structure.lockForStructureChange(command.electionCode());
            VotingCenter center = centers.findByCode(election.getId(), command.centerCode())
                    .orElseThrow(VotingCenterNotFoundException::new);
            var destination = new MunicipalityCode(command.municipalityCode());
            String current = center.getMunicipalityCode().value();
            if (!center.isIn(destination)
                    && centers.countInMunicipality(election.getId(), current) == 1
                    && facts.hasActiveMayorCandidacies(election.getId(), current)) {
                throw new LastCenterRequiredException();
            }
            center.describe(command.name(), command.address(), command.departmentCode(), destination);
            VotingCenter saved = centers.save(center);
            return new UpdateVotingCenterResult(saved.getCode(), saved.getName(), saved.getAddress(),
                    saved.getDepartmentCode(), saved.getMunicipalityCode().value());
        });
    }
}
