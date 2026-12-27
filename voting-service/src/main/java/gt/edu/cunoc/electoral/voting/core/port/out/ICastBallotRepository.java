package gt.edu.cunoc.electoral.voting.core.port.out;

import gt.edu.cunoc.electoral.voting.core.readmodel.MunicipalityBallots;
import gt.edu.cunoc.electoral.voting.core.readmodel.TallyCount;
import gt.edu.cunoc.electoral.voting.domain.CastBallot;
import java.util.List;

// Papeletas emitidas, sin ningún dato de quién votó
public interface ICastBallotRepository {

    void save(CastBallot ballot);

    // Reescribe las papeletas en orden aleatorio: dejan de compartir id de transacción (xmin) y orden físico con su
    // participación
    void shuffle(Long electionId);

    // Solo agregados, nunca papeletas individuales
    List<TallyCount> countsOf(Long electionId);

    // Se puede consultar desde la apertura: no revela preferencias
    List<MunicipalityBallots> ballotsByMunicipality(Long electionId);
}
