package gt.edu.cunoc.electoral.voting.core;

import gt.edu.cunoc.electoral.voting.core.exception.ElectionNotFoundException;
import gt.edu.cunoc.electoral.voting.core.port.out.IBallotOptionRepository;
import gt.edu.cunoc.electoral.voting.core.port.out.IElectionCopyRepository;
import gt.edu.cunoc.electoral.voting.domain.BallotOption;
import gt.edu.cunoc.electoral.voting.domain.ElectionCopy;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

// La jornada según los avisos de electoral-api: preparar la papeleta, abrir y cerrar con su escrutinio
// Cada método corre dentro de la transacción que anota el evento, así que se aplica completo o se vuelve a entregar
@Component
@Slf4j
public class VotingDay {
    private final IElectionCopyRepository elections;
    private final IBallotOptionRepository options;
    private final Scrutiny scrutiny;

    VotingDay(IElectionCopyRepository elections, IBallotOptionRepository options, Scrutiny scrutiny) {
        this.elections = elections;
        this.options = options;
        this.scrutiny = scrutiny;
    }

    public void prepare(ElectionCopy election, List<BallotOption> ballot) {
        elections.saveIfAbsent(election);
        options.insertMissing(ballot);
    }

    public void open(Long electionId) {
        ElectionCopy election = lock(electionId);
        election.open();
        elections.updateStatus(election);
    }

    // El bloqueo exclusivo espera a los votos en curso y deja fuera a los siguientes: lo que se cuenta ya no cambia
    public void close(Long electionId) {
        ElectionCopy election = lock(electionId);
        if (election.isClosed()) {
            return;
        }
        election.close();
        elections.updateStatus(election);
        scrutiny.consolidate(electionId);
        log.info("Elección {} cerrada con su escrutinio", election.getCode());
    }

    // Si la elección aún no llega, el error hace que el aviso se reintente en lugar de perderse
    private ElectionCopy lock(Long electionId) {
        return elections.findByIdForUpdate(electionId).orElseThrow(ElectionNotFoundException::new);
    }
}
