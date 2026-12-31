package gt.edu.cunoc.electoral.padron.core.port.out;

import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentFilter;
import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentPage;
import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentPlacement;
import java.util.Optional;

// Lecturas del padrón sin reconstruir agregados
public interface IEnrollmentQueryRepository {

    Optional<EnrollmentPlacement> placementOf(Long electionId, Long citizenAccountId);

    EnrollmentPage search(Long electionId, EnrollmentFilter filter, int page, int size);
}
