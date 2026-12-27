package gt.edu.cunoc.electoral.partidos.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

// Operaciones JPA sobre candidacies
interface CandidacyJpaRepository extends JpaRepository<CandidacyJpaEntity, Long> {
    // Solo la columna: si la entidad ya estuviera cargada, el bloqueo posterior devolvería su estado anterior
    @Query("select r.electionId from CandidacyJpaEntity r where r.id = ?1")
    Optional<Long> findElectionIdById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from CandidacyJpaEntity r where r.id = ?1")
    Optional<CandidacyJpaEntity> lockById(Long id);
}
