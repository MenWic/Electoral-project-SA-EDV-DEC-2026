package gt.edu.cunoc.electoral.elections.infrastructure.persistence;

import gt.edu.cunoc.electoral.elections.domain.VotingCenter;
import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;

// Traduce entre el dominio y la entidad JPA de centros
final class VotingCenterPersistenceMapper {
    private VotingCenterPersistenceMapper() { }

    static VotingCenterJpaEntity toEntity(VotingCenter center) {
        return new VotingCenterJpaEntity(center.getId(), center.getElectionId(), center.getCode(),
                center.getName(), center.getAddress(), center.getDepartmentCode(),
                center.getMunicipalityCode().value());
    }

    static VotingCenter toDomain(VotingCenterJpaEntity entity) {
        return new VotingCenter(entity.getId(), entity.getElectionId(), entity.getCode(), entity.getName(),
                entity.getAddress(), entity.getDepartmentCode(), new MunicipalityCode(entity.getMunicipalityCode()));
    }
}
