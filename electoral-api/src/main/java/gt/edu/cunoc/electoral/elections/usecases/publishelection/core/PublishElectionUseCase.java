package gt.edu.cunoc.electoral.elections.usecases.publishelection.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionNotFoundException;
import gt.edu.cunoc.electoral.elections.core.port.out.IElectionRepository;
import gt.edu.cunoc.electoral.elections.domain.Election;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "publicar elección": la termina cuando sus resultados definitivos ya son públicos, y desde entonces se
// puede configurar otra
@Service
@Slf4j
public class PublishElectionUseCase {
    private final IElectionRepository elections;

    public PublishElectionUseCase(IElectionRepository elections) {
        this.elections = elections;
    }

    @Transactional
    public void execute(PublishElectionCommand command) {
        Election election = elections.findByIdForUpdate(command.electionId())
                .orElseThrow(ElectionNotFoundException::new);
        election.publish();
        elections.save(election);
        log.info("Elección {}: publicada", election.getCode());
    }
}
