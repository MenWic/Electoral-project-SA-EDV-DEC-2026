package gt.edu.cunoc.electoral.elections.infrastructure.persistence;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface VotingTableJpaRepository extends JpaRepository<VotingTableJpaEntity, Long> {

    Optional<VotingTableJpaEntity> findByCenterIdAndCode(Long centerId, String code);
}
