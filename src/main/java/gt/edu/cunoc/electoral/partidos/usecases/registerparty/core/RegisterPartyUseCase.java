package gt.edu.cunoc.electoral.partidos.usecases.registerparty.core;

import gt.edu.cunoc.electoral.partidos.core.SubmissionResult;
import gt.edu.cunoc.electoral.partidos.core.Submissions;
import org.springframework.stereotype.Service;

// Caso de uso RegisterParty.
@Service
public class RegisterPartyUseCase {
    private final Submissions service;

    public RegisterPartyUseCase(Submissions service) {
        this.service = service;
    }

    public SubmissionResult execute(RegisterPartyCommand input) {
        return service.party(input.code(), null, input.actor(), input.fields(), input.documents());
    }
}
