package gt.edu.cunoc.electoral.elections.usecases.registervotingcenter.core;

import gt.edu.cunoc.electoral.elections.core.StructureChangeGuard;
import gt.edu.cunoc.electoral.elections.core.TerritoryVerifier;
import gt.edu.cunoc.electoral.elections.core.port.out.IVotingCenterRepository;
import gt.edu.cunoc.electoral.elections.domain.Election;
import gt.edu.cunoc.electoral.elections.domain.VotingCenter;
import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

// Caso de uso "crear centro": el municipio se valida en RENAP antes de abrir la transacción
@Service
@Slf4j
public class RegisterVotingCenterUseCase {
    private final IVotingCenterRepository centers;
    private final StructureChangeGuard structure;
    private final TerritoryVerifier territories;
    private final TransactionTemplate transactions;

    public RegisterVotingCenterUseCase(IVotingCenterRepository centers, StructureChangeGuard structure,
            TerritoryVerifier territories, TransactionTemplate transactions) {
        this.centers = centers;
        this.structure = structure;
        this.territories = territories;
        this.transactions = transactions;
    }

    public RegisterVotingCenterResult execute(RegisterVotingCenterCommand command) {
        structure.check(command.electionCode());
        territories.verify(command.departmentCode(), command.municipalityCode());
        return transactions.execute(status -> {
            Election election = structure.lockForStructureChange(command.electionCode());
            VotingCenter saved = centers.save(VotingCenter.register(election.getId(), command.code(), command.name(),
                    command.address(), command.departmentCode(), new MunicipalityCode(command.municipalityCode())));
            log.info("Centro {} registrado en la elección {}", saved.getCode(), command.electionCode());
            return new RegisterVotingCenterResult(saved.getCode(), saved.getName(), saved.getAddress(),
                    saved.getDepartmentCode(), saved.getMunicipalityCode().value());
        });
    }
}
