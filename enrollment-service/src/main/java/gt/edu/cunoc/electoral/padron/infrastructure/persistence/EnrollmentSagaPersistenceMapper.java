package gt.edu.cunoc.electoral.padron.infrastructure.persistence;

import gt.edu.cunoc.electoral.padron.domain.EnrollmentSaga;
import gt.edu.cunoc.electoral.padron.domain.SagaStep;

// Traduce entre el dominio y la entidad JPA de las SAGA
final class EnrollmentSagaPersistenceMapper {
    private EnrollmentSagaPersistenceMapper() { }

    static EnrollmentSagaJpaEntity toEntity(EnrollmentSaga saga) {
        return new EnrollmentSagaJpaEntity(saga.getId(), saga.getElectionId(), saga.getCitizenAccountId(),
                saga.getStatus(), saga.getFailureReason(), saga.getStartedAt(), saga.getExpiresAt(),
                saga.getSteps().stream()
                        .map(step -> new SagaStepEmbeddable(step.name(), step.occurredAt()))
                        .toList());
    }

    static EnrollmentSaga toDomain(EnrollmentSagaJpaEntity entity) {
        return new EnrollmentSaga(entity.getId(), entity.getElectionId(), entity.getCitizenAccountId(),
                entity.getStatus(), entity.getFailureReason(), entity.getStartedAt(), entity.getExpiresAt(),
                entity.getSteps().stream()
                        .map(step -> new SagaStep(step.name(), step.occurredAt()))
                        .toList());
    }
}
