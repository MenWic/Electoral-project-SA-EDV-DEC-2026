package gt.edu.cunoc.electoral.notifications.infrastructure.persistence;

import gt.edu.cunoc.electoral.notifications.core.port.out.INotificationRepository;
import gt.edu.cunoc.electoral.notifications.domain.Notification;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

// Cada escritura confirma su estado antes de devolver el control al remitente
@Repository
class NotificationPersistenceAdapter implements INotificationRepository {
    private final NotificationJpaRepository repository;

    NotificationPersistenceAdapter(NotificationJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Notification save(Notification notification) {
        var entity = NotificationPersistenceMapper.toEntity(notification);
        return NotificationPersistenceMapper.toDomain(repository.save(entity));
    }
}
