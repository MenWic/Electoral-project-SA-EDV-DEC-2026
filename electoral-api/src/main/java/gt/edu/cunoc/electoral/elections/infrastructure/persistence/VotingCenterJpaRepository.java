package gt.edu.cunoc.electoral.elections.infrastructure.persistence;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

// Acceso JPA a los centros de votación
interface VotingCenterJpaRepository extends JpaRepository<VotingCenterJpaEntity, Long> {

    long countByElectionIdAndMunicipalityCode(Long electionId, String municipalityCode);

    Optional<VotingCenterJpaEntity> findByElectionIdAndCode(Long electionId, String code);
}
