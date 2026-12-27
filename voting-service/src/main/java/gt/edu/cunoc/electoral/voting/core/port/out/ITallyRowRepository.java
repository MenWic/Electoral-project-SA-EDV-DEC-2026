package gt.edu.cunoc.electoral.voting.core.port.out;

import gt.edu.cunoc.electoral.voting.domain.TallyRow;
import java.util.List;

// Conteo que dejó el escrutinio. Se escribe una sola vez, al cerrar
public interface ITallyRowRepository {

    void insertAll(Long electionId, List<TallyRow> rows);

    List<TallyRow> rowsOf(Long electionId);
}
