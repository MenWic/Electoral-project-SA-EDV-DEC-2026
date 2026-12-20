package gt.edu.cunoc.electoral.partidos.usecases.correctparty.core;

import gt.edu.cunoc.electoral.partidos.core.SubmissionResult;
import gt.edu.cunoc.electoral.partidos.core.Submissions;
import org.springframework.stereotype.Service;

// Caso de uso CorrectParty.
@Service
public class CorrectPartyUseCase {
    private final Submissions service;

    public CorrectPartyUseCase(Submissions service) {
        this.service = service;
    }

    public SubmissionResult execute(CorrectPartyCommand input) {
        return service.party(null, input.id(), input.actor(), input.fields(), input.documents());
    }
}
