package gt.edu.cunoc.electoral.padron.infrastructure.persistence;

import gt.edu.cunoc.electoral.padron.domain.Enrollment;

// Traduce entre el dominio y la entidad JPA de empadronamientos.
final class EnrollmentPersistenceMapper {
    private EnrollmentPersistenceMapper() { }

    static EnrollmentJpaEntity toEntity(Enrollment enrollment) {
        return new EnrollmentJpaEntity(enrollment.getId(), enrollment.getElectionId(),
                enrollment.getCitizenAccountId(), enrollment.getCitizenCui(), enrollment.getMunicipalityCode(),
                enrollment.isEnabledVerified(), enrollment.getTableSeatId(), enrollment.getEnrolledAt());
    }

    static Enrollment toDomain(EnrollmentJpaEntity entity) {
        return new Enrollment(entity.getId(), entity.getElectionId(), entity.getCitizenAccountId(),
                entity.getCitizenCui(), entity.getMunicipalityCode(), entity.isEnabledVerified(),
                entity.getTableSeatId(), entity.getEnrolledAt());
    }
}
