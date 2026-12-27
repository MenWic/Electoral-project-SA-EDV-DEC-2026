package gt.edu.cunoc.electoral.voting.core.port.out;

import gt.edu.cunoc.electoral.voting.domain.ElectionCopy;
import java.util.Optional;

public interface IElectionCopyRepository {

    void saveIfAbsent(ElectionCopy election);

    void updateStatus(ElectionCopy election);

    Optional<ElectionCopy> findByCode(String code);

    // Compartido entre votos simultáneos; el cierre espera a que terminen
    Optional<ElectionCopy> findByCodeForShare(String code);

    Optional<ElectionCopy> findByCodeForUpdate(String code);

    Optional<ElectionCopy> findByIdForUpdate(Long electionId);
}
