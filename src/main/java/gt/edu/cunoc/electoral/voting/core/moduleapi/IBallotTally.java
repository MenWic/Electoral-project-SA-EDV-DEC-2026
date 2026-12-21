package gt.edu.cunoc.electoral.voting.core.moduleapi;

import java.util.List;

// Solo agregados para results, nunca papeletas individuales
public interface IBallotTally {

    // Con la elección ya cerrada: votos por municipio, cargo y opción (o en blanco)
    List<TallyCount> countsOf(Long electionId);

    // Opciones congeladas de la papeleta, para registrar también las que no recibieron votos
    List<TallyOption> optionsOf(Long electionId);

    // Papeletas aceptadas por municipio; se puede consultar desde la apertura (no revela preferencias)
    List<MunicipalityBallots> ballotsByMunicipality(Long electionId);
}
