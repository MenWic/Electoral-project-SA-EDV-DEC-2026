package gt.edu.cunoc.electoral.padron.core.port.out;

import gt.edu.cunoc.electoral.padron.domain.ElectionCopy;
import java.util.Optional;

public interface IElectionCopyRepository {

    void saveIfAbsent(ElectionCopy election);

    Optional<ElectionCopy> findByCode(String code);
}
