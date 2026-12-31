package gt.edu.cunoc.electoral.elections.infrastructure.persistence;

import gt.edu.cunoc.electoral.elections.domain.VotingTable;

// Traduce entre el dominio y la entidad JPA de mesas
final class VotingTablePersistenceMapper {
    private VotingTablePersistenceMapper() { }

    static VotingTableJpaEntity toEntity(VotingTable table) {
        return new VotingTableJpaEntity(table.getId(), table.getCenterId(), table.getCode(), table.getCapacity(),
                table.getOccupied());
    }

    static VotingTable toDomain(VotingTableJpaEntity entity) {
        return new VotingTable(entity.getId(), entity.getCenterId(), entity.getCode(), entity.getCapacity(),
                entity.getOccupied());
    }
}
