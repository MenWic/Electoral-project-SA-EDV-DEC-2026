package gt.edu.cunoc.electoral.elections.core.moduleapi;

import java.util.List;

// Estructura de centros y mesas para partidos (alcaldías) y padron (copia al programar).
public interface IVotingStructureLookup {
    boolean municipalityHasCenters(Long electionId, String municipalityCode);

    List<TableSnapshot> tablesOf(Long electionId);
}
