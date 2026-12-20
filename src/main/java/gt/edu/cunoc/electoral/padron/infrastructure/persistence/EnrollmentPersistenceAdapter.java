package gt.edu.cunoc.electoral.padron.infrastructure.persistence;

import gt.edu.cunoc.electoral.padron.core.exception.AlreadyEnrolledException;
import gt.edu.cunoc.electoral.padron.core.port.out.IEnrollmentRepository;
import gt.edu.cunoc.electoral.padron.domain.Enrollment;
import gt.edu.cunoc.electoral.shared.persistence.ConstraintNames;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

// Adaptador de salida: empadronamientos con Spring Data JPA. La restricción gana la carrera de dos
// solicitudes simultáneas del mismo ciudadano y se traduce a 409.
@Component
class EnrollmentPersistenceAdapter implements IEnrollmentRepository {
    private final EnrollmentJpaRepository enrollments;

    EnrollmentPersistenceAdapter(EnrollmentJpaRepository enrollments) {
        this.enrollments = enrollments;
    }

    @Override
    public Enrollment save(Enrollment enrollment) {
        try {
            return EnrollmentPersistenceMapper.toDomain(
                    enrollments.saveAndFlush(EnrollmentPersistenceMapper.toEntity(enrollment)));
        } catch (DataIntegrityViolationException violation) {
            if (ConstraintNames.matches(violation, "uk_enrollments_citizen")) {
                throw new AlreadyEnrolledException();
            }
            throw violation;
        }
    }

    @Override
    public boolean existsFor(Long electionId, Long citizenAccountId) {
        return enrollments.existsByElectionIdAndCitizenAccountId(electionId, citizenAccountId);
    }
}
