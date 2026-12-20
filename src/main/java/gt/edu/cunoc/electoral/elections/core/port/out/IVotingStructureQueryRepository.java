package gt.edu.cunoc.electoral.elections.core.port.out;

import gt.edu.cunoc.electoral.elections.core.readmodel.CenterStructure;
import java.util.List;

// Lecturas de la estructura de centros y mesas, sin reconstruir agregados.
public interface IVotingStructureQueryRepository {
    List<CenterStructure> structureOf(Long electionId);
}
