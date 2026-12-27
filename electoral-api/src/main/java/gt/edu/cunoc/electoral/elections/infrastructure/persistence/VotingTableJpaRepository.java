package gt.edu.cunoc.electoral.elections.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

// Acceso JPA a las mesas
interface VotingTableJpaRepository extends JpaRepository<VotingTableJpaEntity, Long> {

    Optional<VotingTableJpaEntity> findByCenterIdAndCode(Long centerId, String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from VotingTableJpaEntity t where t.id = :id")
    Optional<VotingTableJpaEntity> findByIdForUpdate(Long id);
}
