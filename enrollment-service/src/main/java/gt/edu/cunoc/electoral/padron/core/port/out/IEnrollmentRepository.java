package gt.edu.cunoc.electoral.padron.core.port.out;

import gt.edu.cunoc.electoral.padron.domain.Enrollment;

// Padrón: un ciudadano aparece una sola vez por elección
public interface IEnrollmentRepository {

    Enrollment save(Enrollment enrollment);

    boolean existsFor(Long electionId, Long citizenAccountId);
}
