package gt.edu.cunoc.electoral.padron.core.moduleapi;

import java.util.List;

// Empadronados por municipio para results. Incluye con cero los municipios con mesas y sin empadronados
public interface IEnrollmentStats {
    List<MunicipalityEnrollment> enrolledByMunicipality(Long electionId);
}
