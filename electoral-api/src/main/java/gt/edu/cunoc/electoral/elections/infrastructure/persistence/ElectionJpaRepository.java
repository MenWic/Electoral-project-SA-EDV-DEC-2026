package gt.edu.cunoc.electoral.elections.infrastructure.persistence;

import gt.edu.cunoc.electoral.elections.domain.ElectionStatus;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

// Acceso JPA a las elecciones
interface ElectionJpaRepository extends JpaRepository<ElectionJpaEntity, Long> {

    Optional<ElectionJpaEntity> findByCode(String code);

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select e from ElectionJpaEntity e where e.id = :id")
    Optional<ElectionJpaEntity> findByIdForShare(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from ElectionJpaEntity e where e.id = :id")
    Optional<ElectionJpaEntity> findByIdForUpdate(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from ElectionJpaEntity e where e.code = :code")
    Optional<ElectionJpaEntity> findByCodeForUpdate(String code);

    boolean existsByStatusNot(ElectionStatus status);

    List<ElectionJpaEntity> findAllByOrderByIdDesc();
}
