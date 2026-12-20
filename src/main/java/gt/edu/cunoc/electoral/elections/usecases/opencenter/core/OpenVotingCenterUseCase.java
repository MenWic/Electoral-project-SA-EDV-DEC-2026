package gt.edu.cunoc.electoral.elections.usecases.opencenter.core;

import gt.edu.cunoc.electoral.elections.core.StructureChangeGuard;
import gt.edu.cunoc.electoral.elections.core.TerritoryVerifier;
import gt.edu.cunoc.electoral.elections.core.port.out.IVotingCenterRepository;
import gt.edu.cunoc.electoral.elections.domain.Election;
import gt.edu.cunoc.electoral.elections.domain.VotingCenter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

// Caso de uso "crear centro": el municipio se valida en RENAP antes de abrir la transacción.
@Service
public class OpenVotingCenterUseCase {
    private final IVotingCenterRepository centers;
    private final StructureChangeGuard structure;
    private final TerritoryVerifier territories;
    private final TransactionTemplate transactions;

    public OpenVotingCenterUseCase(IVotingCenterRepository centers, StructureChangeGuard structure,
            TerritoryVerifier territories, TransactionTemplate transactions) {
        this.centers = centers;
        this.structure = structure;
        this.territories = territories;
        this.transactions = transactions;
    }

    public OpenVotingCenterResult execute(OpenVotingCenterCommand command) {
        territories.verify(command.departmentCode(), command.municipalityCode());
        return transactions.execute(status -> {
            Election election = structure.lockForStructureChange(command.electionCode());
            VotingCenter saved = centers.save(VotingCenter.open(election.getId(), command.code(), command.name(),
                    command.address(), command.departmentCode(), command.municipalityCode()));
            return new OpenVotingCenterResult(saved.getCode(), saved.getName(), saved.getAddress(),
                    saved.getDepartmentCode(), saved.getMunicipalityCode());
        });
    }
}
