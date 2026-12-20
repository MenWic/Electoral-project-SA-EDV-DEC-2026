package gt.edu.cunoc.electoral.elections.infrastructure.persistence;

import gt.edu.cunoc.electoral.elections.core.exception.VotingCenterCodeAlreadyTakenException;
import gt.edu.cunoc.electoral.elections.core.port.out.IVotingCenterRepository;
import gt.edu.cunoc.electoral.elections.domain.Codes;
import gt.edu.cunoc.electoral.elections.domain.VotingCenter;
import gt.edu.cunoc.electoral.shared.persistence.ConstraintNames;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

// Adaptador de salida: centros de votación con Spring Data JPA.
@Component
class VotingCenterPersistenceAdapter implements IVotingCenterRepository {
    private final VotingCenterJpaRepository centers;

    VotingCenterPersistenceAdapter(VotingCenterJpaRepository centers) {
        this.centers = centers;
    }

    @Override
    public VotingCenter save(VotingCenter center) {
        try {
            return VotingCenterPersistenceMapper.toDomain(
                    centers.saveAndFlush(VotingCenterPersistenceMapper.toEntity(center)));
        } catch (DataIntegrityViolationException violation) {
            if (ConstraintNames.matches(violation, "uk_voting_centers_code")) {
                throw new VotingCenterCodeAlreadyTakenException(center.getCode());
            }
            throw violation;
        }
    }

    @Override
    public Optional<VotingCenter> findByCode(Long electionId, String code) {
        return centers.findByElectionIdAndCode(electionId, Codes.normalize(code))
                .map(VotingCenterPersistenceMapper::toDomain);
    }

    @Override
    public long countInMunicipality(Long electionId, String municipalityCode) {
        return centers.countByElectionIdAndMunicipalityCode(electionId, municipalityCode);
    }

    @Override
    public void delete(VotingCenter center) {
        centers.deleteById(center.getId());
    }
}
