package gt.edu.cunoc.electoral.elections.usecases.createelection.core;

import gt.edu.cunoc.electoral.elections.core.exception.UnpublishedElectionExistsException;
import gt.edu.cunoc.electoral.elections.core.port.out.IElectionRepository;
import gt.edu.cunoc.electoral.elections.core.readmodel.ElectionDetails;
import gt.edu.cunoc.electoral.elections.domain.Election;
import gt.edu.cunoc.electoral.elections.domain.ElectionCalendar;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "crear elección": nace en CONFIGURACION y solo puede haber una sin publicar
@Service
@Slf4j
public class CreateElectionUseCase {
    private final IElectionRepository elections;

    public CreateElectionUseCase(IElectionRepository elections) {
        this.elections = elections;
    }

    @Transactional
    public ElectionDetails execute(CreateElectionCommand command) {
        // Da un mensaje claro sin intentar guardar; si dos llegan a la vez, decide el índice único de la base
        if (elections.existsUnpublished()) {
            throw new UnpublishedElectionExistsException();
        }
        var calendar = new ElectionCalendar(command.partyDeadline(), command.candidacyDeadline(),
                command.enrollmentDeadline(), command.startsAt(), command.closesAt());
        Election saved = elections.save(Election.configure(command.code(), command.name(), calendar));
        log.info("Elección {} creada en CONFIGURACION", saved.getCode());
        return ElectionDetails.of(saved);
    }
}
