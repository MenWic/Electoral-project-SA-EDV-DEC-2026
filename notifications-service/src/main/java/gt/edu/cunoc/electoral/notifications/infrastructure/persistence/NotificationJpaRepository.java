package gt.edu.cunoc.electoral.notifications.infrastructure.persistence;

import gt.edu.cunoc.electoral.notifications.domain.NotificationStatus;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

// Acceso JPA al registro de notificaciones
interface NotificationJpaRepository extends JpaRepository<NotificationJpaEntity, Long> {
    List<NotificationJpaEntity> findTop20ByStatusAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAscIdAsc(
            NotificationStatus status, Instant now);
}
