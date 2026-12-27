package gt.edu.cunoc.electoral.padron.core.port.out;

import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentFilter;
import gt.edu.cunoc.electoral.padron.core.readmodel.TableOccupancy;
import java.util.Optional;

// Ocupación de las mesas según electoral-api. Vacío = no respondió: nunca se inventa un valor
public interface ITableOccupancy {
    Optional<TableOccupancy> summaryOf(Long electionId, EnrollmentFilter filter);
}
