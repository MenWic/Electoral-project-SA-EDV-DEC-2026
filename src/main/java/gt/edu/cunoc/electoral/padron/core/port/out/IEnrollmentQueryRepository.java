package gt.edu.cunoc.electoral.padron.core.port.out;

import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentFilter;
import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentPage;
import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentPlacement;
import gt.edu.cunoc.electoral.padron.core.readmodel.TableOccupancy;
import java.util.List;
import java.util.Optional;

// Lecturas del padrón sin reconstruir agregados.
public interface IEnrollmentQueryRepository {

    Optional<EnrollmentPlacement> placementOf(Long electionId, Long citizenAccountId);

    EnrollmentPage search(Long electionId, EnrollmentFilter filter, int page, int size);

    List<TableOccupancy> occupancy(Long electionId, String municipalityCode);
}
