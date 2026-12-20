package gt.edu.cunoc.electoral.elections.usecases.create.core;

import gt.edu.cunoc.electoral.elections.core.exception.UnpublishedElectionExistsException;
import gt.edu.cunoc.electoral.elections.core.port.out.IElectionRepository;
import gt.edu.cunoc.electoral.elections.core.readmodel.ElectionDetails;
import gt.edu.cunoc.electoral.elections.domain.Election;
import gt.edu.cunoc.electoral.elections.domain.ElectionCalendar;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "crear elección": nace en CONFIGURACION y solo puede haber una sin publicar.
@Service
public class CreateElectionUseCase {
    private final IElectionRepository elections;

    public CreateElectionUseCase(IElectionRepository elections) {
        this.elections = elections;
    }

    @Transactional
    public ElectionDetails execute(CreateElectionCommand command) {
        if (elections.existsUnpublished()) {
            throw new UnpublishedElectionExistsException();
        }
        var calendar = new ElectionCalendar(command.partyDeadline(), command.candidacyDeadline(),
                command.enrollmentDeadline(), command.startsAt(), command.closesAt());
        Election saved = elections.save(Election.configure(command.code(), command.name(), calendar));
        return ElectionDetails.of(saved);
    }
}
