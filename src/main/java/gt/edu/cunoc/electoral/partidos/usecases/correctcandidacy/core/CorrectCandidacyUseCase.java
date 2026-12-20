package gt.edu.cunoc.electoral.partidos.usecases.correctcandidacy.core;

import gt.edu.cunoc.electoral.partidos.core.SubmissionResult;
import gt.edu.cunoc.electoral.partidos.core.Submissions;
import org.springframework.stereotype.Service;

// Caso de uso CorrectCandidacy.
@Service
public class CorrectCandidacyUseCase {
    private final Submissions service;

    public CorrectCandidacyUseCase(Submissions service) {
        this.service = service;
    }

    public SubmissionResult execute(CorrectCandidacyCommand input) {
        return service.candidate(null, input.id(), input.actor(), input.fields(), input.documents());
    }
}
