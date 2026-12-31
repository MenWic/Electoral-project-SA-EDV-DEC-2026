package gt.edu.cunoc.electoral.notifications.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

// Acceso JPA al registro de notificaciones
interface NotificationJpaRepository extends JpaRepository<NotificationJpaEntity, Long> {
}
