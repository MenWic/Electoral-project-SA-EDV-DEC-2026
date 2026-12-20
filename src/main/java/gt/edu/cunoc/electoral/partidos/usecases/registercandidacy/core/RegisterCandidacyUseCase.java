package gt.edu.cunoc.electoral.partidos.usecases.registercandidacy.core;

import gt.edu.cunoc.electoral.partidos.core.SubmissionResult;
import gt.edu.cunoc.electoral.partidos.core.Submissions;
import org.springframework.stereotype.Service;

// Caso de uso RegisterCandidacy.
@Service
public class RegisterCandidacyUseCase {
    private final Submissions service;

    public RegisterCandidacyUseCase(Submissions service) {
        this.service = service;
    }

    public SubmissionResult execute(RegisterCandidacyCommand input) {
        return service.candidate(input.code(), null, input.actor(), input.fields(), input.documents());
    }
}
