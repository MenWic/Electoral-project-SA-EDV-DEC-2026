package gt.edu.cunoc.electoral.notifications.infrastructure.persistence;

import gt.edu.cunoc.electoral.notifications.core.port.out.INotificationRepository;
import gt.edu.cunoc.electoral.notifications.domain.Notification;
import gt.edu.cunoc.electoral.notifications.domain.NotificationStatus;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Repository;

// Adaptador de salida: guarda la notificación en la transacción del evento o, al enviarla, en una propia
@Repository
class NotificationPersistenceAdapter implements INotificationRepository {
    private final NotificationJpaRepository repository;

    NotificationPersistenceAdapter(NotificationJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Notification save(Notification notification) {
        var entity = NotificationPersistenceMapper.toEntity(notification);
        return NotificationPersistenceMapper.toDomain(repository.save(entity));
    }

    @Override
    public List<Notification> findDue(Instant now) {
        return repository.findTop20ByStatusAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAscIdAsc(
                        NotificationStatus.PENDIENTE, now).stream()
                .map(NotificationPersistenceMapper::toDomain)
                .toList();
    }
}
