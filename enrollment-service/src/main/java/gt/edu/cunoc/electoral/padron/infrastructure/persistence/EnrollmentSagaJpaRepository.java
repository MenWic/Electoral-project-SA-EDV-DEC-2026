package gt.edu.cunoc.electoral.padron.infrastructure.persistence;

import gt.edu.cunoc.electoral.padron.domain.SagaStatus;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

// Acceso JPA a las SAGA de empadronamiento
interface EnrollmentSagaJpaRepository extends JpaRepository<EnrollmentSagaJpaEntity, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM EnrollmentSagaJpaEntity s WHERE s.id = :id")
    Optional<EnrollmentSagaJpaEntity> findByIdForUpdate(UUID id);

    @Query("""
            SELECT s.id FROM EnrollmentSagaJpaEntity s
             WHERE s.status = :compensating OR (s.status = :started AND s.expiresAt <= :now)
             ORDER BY s.startedAt
            """)
    List<UUID> findUnfinished(SagaStatus started, SagaStatus compensating, Instant now, Limit limit);
}
