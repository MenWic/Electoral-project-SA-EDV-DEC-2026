package gt.edu.cunoc.electoral.partidos.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

// Operaciones JPA sobre candidacies.
interface CandidacyJpaRepository extends JpaRepository<CandidacyJpaEntity, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from CandidacyJpaEntity r where r.id = ?1")
    Optional<CandidacyJpaEntity> lockById(Long id);
}
