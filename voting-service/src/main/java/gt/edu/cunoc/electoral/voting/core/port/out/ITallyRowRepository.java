package gt.edu.cunoc.electoral.voting.core.port.out;

import gt.edu.cunoc.electoral.voting.domain.TallyRow;
import java.util.List;

public interface ITallyRowRepository {

    void insertAll(Long electionId, List<TallyRow> rows);

    List<TallyRow> rowsOf(Long electionId);
}
