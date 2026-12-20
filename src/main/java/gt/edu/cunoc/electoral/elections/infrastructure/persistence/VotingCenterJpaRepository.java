package gt.edu.cunoc.electoral.elections.infrastructure.persistence;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface VotingCenterJpaRepository extends JpaRepository<VotingCenterJpaEntity, Long> {

    Optional<VotingCenterJpaEntity> findByElectionIdAndCode(Long electionId, String code);
}
