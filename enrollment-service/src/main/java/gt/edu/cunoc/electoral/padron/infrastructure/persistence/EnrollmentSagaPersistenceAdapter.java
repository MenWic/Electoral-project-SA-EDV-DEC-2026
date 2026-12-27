package gt.edu.cunoc.electoral.padron.infrastructure.persistence;

import gt.edu.cunoc.electoral.padron.core.exception.EnrollmentInProgressException;
import gt.edu.cunoc.electoral.padron.core.port.out.IEnrollmentSagaRepository;
import gt.edu.cunoc.electoral.padron.domain.EnrollmentSaga;
import gt.edu.cunoc.electoral.padron.domain.SagaStatus;
import gt.edu.cunoc.electoral.shared.persistence.ConstraintNames;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;

// Adaptador de salida: ejecuciones de la SAGA con Spring Data JPA. El índice único parcial decide cuál de dos
// solicitudes simultáneas del mismo ciudadano queda viva
@Component
class EnrollmentSagaPersistenceAdapter implements IEnrollmentSagaRepository {
    private final EnrollmentSagaJpaRepository sagas;

    EnrollmentSagaPersistenceAdapter(EnrollmentSagaJpaRepository sagas) {
        this.sagas = sagas;
    }

    @Override
    public void save(EnrollmentSaga saga) {
        try {
            sagas.saveAndFlush(EnrollmentSagaPersistenceMapper.toEntity(saga));
        } catch (DataIntegrityViolationException violation) {
            if (ConstraintNames.matches(violation, "uk_enrollment_sagas_live")) {
                throw new EnrollmentInProgressException();
            }
            throw violation;
        }
    }

    @Override
    public Optional<EnrollmentSaga> findByIdForUpdate(UUID id) {
        return sagas.findByIdForUpdate(id).map(EnrollmentSagaPersistenceMapper::toDomain);
    }

    @Override
    public List<UUID> findUnfinished(Instant now, int limit) {
        return sagas.findUnfinished(SagaStatus.INICIADA, SagaStatus.COMPENSANDO, now, Limit.of(limit));
    }
}
