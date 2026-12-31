package gt.edu.cunoc.electoral.elections.core.moduleapi;

// Estructura de centros para partidos: solo hay candidaturas a alcaldía en municipios con centros
public interface IVotingStructureLookup {
    boolean municipalityHasCenters(Long electionId, String municipalityCode);
}
