package gt.edu.cunoc.electoral.padron.core.port.out;

import gt.edu.cunoc.electoral.padron.domain.Enrollment;

public interface IEnrollmentRepository {

    Enrollment save(Enrollment enrollment);

    boolean existsFor(Long electionId, Long citizenAccountId);
}
