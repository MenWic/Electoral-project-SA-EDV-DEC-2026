package gt.edu.cunoc.electoral.partidos.infrastructure.persistence;

import gt.edu.cunoc.electoral.partidos.domain.RequestType;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

// Operaciones JPA sobre review_records
interface ReviewRecordJpaRepository extends JpaRepository<ReviewRecordJpaEntity, Long> {
    List<ReviewRecordJpaEntity> findByRequestTypeAndRequestIdOrderById(RequestType type, Long requestId);

    List<ReviewRecordJpaEntity> findByRequestTypeAndRequestIdInOrderById(RequestType type, Collection<Long> requestIds);
}
