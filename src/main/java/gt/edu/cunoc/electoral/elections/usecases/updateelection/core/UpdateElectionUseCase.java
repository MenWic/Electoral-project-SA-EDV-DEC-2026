package gt.edu.cunoc.electoral.elections.usecases.updateelection.core;

import gt.edu.cunoc.electoral.elections.core.moduleapi.ElectionNotFoundException;
import gt.edu.cunoc.electoral.elections.core.port.out.IElectionRepository;
import gt.edu.cunoc.electoral.elections.core.readmodel.ElectionDetails;
import gt.edu.cunoc.electoral.elections.domain.Election;
import gt.edu.cunoc.electoral.elections.domain.ElectionCalendar;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "modificar elección": nombre y plazos, solo en CONFIGURACION y respetando el orden
@Service
public class UpdateElectionUseCase {
    private final IElectionRepository elections;

    public UpdateElectionUseCase(IElectionRepository elections) {
        this.elections = elections;
    }

    @Transactional
    public ElectionDetails execute(UpdateElectionCommand command) {
        Election election = elections.findByCodeForUpdate(command.code()).orElseThrow(ElectionNotFoundException::new);
        // Primero el estado (409) y después el calendario (422)
        election.requireEditable();
        var calendar = new ElectionCalendar(command.partyDeadline(), command.candidacyDeadline(),
                command.enrollmentDeadline(), command.startsAt(), command.closesAt());
        election.reschedule(command.name(), calendar);
        return ElectionDetails.of(elections.save(election));
    }
}
