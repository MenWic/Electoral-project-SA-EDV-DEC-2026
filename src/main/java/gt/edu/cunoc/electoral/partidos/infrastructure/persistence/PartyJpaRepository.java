package gt.edu.cunoc.electoral.partidos.infrastructure.persistence;

import gt.edu.cunoc.electoral.partidos.domain.ReviewStatus;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

// Operaciones JPA sobre parties.
interface PartyJpaRepository extends JpaRepository<PartyJpaEntity, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from PartyJpaEntity r where r.id = ?1")
    Optional<PartyJpaEntity> lockById(Long id);

    Optional<PartyJpaEntity> findByElectionIdAndRepresentativeAccountIdAndStatusNot(
            Long electionId, Long representative, ReviewStatus excluded);
}
