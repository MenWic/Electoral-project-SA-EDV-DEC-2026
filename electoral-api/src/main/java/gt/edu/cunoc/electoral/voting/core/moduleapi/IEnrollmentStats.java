package gt.edu.cunoc.electoral.voting.core.moduleapi;

import java.util.List;

// Empadronados por municipio para results. Incluye con cero los municipios de la elección sin empadronados
public interface IEnrollmentStats {
    List<MunicipalityEnrollment> enrolledByMunicipality(Long electionId);
}
