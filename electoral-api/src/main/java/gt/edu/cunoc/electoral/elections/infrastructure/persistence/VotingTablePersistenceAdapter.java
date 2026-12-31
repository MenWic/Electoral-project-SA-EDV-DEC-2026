package gt.edu.cunoc.electoral.elections.infrastructure.persistence;

import gt.edu.cunoc.electoral.elections.core.exception.VotingTableCodeAlreadyTakenException;
import gt.edu.cunoc.electoral.elections.core.port.out.IVotingTableRepository;
import gt.edu.cunoc.electoral.elections.domain.Codes;
import gt.edu.cunoc.electoral.elections.domain.VotingTable;
import gt.edu.cunoc.electoral.shared.persistence.ConstraintNames;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

// Adaptador de salida: mesas de votación con Spring Data JPA
@Component
class VotingTablePersistenceAdapter implements IVotingTableRepository {
    private final VotingTableJpaRepository tables;

    VotingTablePersistenceAdapter(VotingTableJpaRepository tables) {
        this.tables = tables;
    }

    @Override
    public VotingTable save(VotingTable table) {
        try {
            return VotingTablePersistenceMapper.toDomain(
                    tables.saveAndFlush(VotingTablePersistenceMapper.toEntity(table)));
        } catch (DataIntegrityViolationException violation) {
            if (ConstraintNames.matches(violation, "uk_voting_tables_code")) {
                throw new VotingTableCodeAlreadyTakenException(table.getCode());
            }
            throw violation;
        }
    }

    @Override
    public Optional<VotingTable> findByCode(Long centerId, String code) {
        return tables.findByCenterIdAndCode(centerId, Codes.normalize(code))
                .map(VotingTablePersistenceMapper::toDomain);
    }

    @Override
    public Optional<VotingTable> findByIdForUpdate(Long id) {
        return tables.findByIdForUpdate(id).map(VotingTablePersistenceMapper::toDomain);
    }

    @Override
    public void delete(VotingTable table) {
        tables.deleteById(table.getId());
    }
}
