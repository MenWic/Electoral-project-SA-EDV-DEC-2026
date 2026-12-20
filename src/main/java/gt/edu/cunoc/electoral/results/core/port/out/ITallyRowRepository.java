package gt.edu.cunoc.electoral.results.core.port.out;

import gt.edu.cunoc.electoral.results.domain.TallyRow;
import java.util.List;

public interface ITallyRowRepository {

    boolean existsFor(Long electionId);

    void insertMissing(Long electionId, List<TallyRow> rows);

    List<TallyRow> rowsOf(Long electionId);
}
