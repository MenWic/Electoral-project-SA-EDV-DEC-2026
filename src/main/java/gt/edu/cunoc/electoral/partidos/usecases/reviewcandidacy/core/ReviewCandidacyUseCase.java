package gt.edu.cunoc.electoral.partidos.usecases.reviewcandidacy.core;

import gt.edu.cunoc.electoral.partidos.core.ReviewService;
import gt.edu.cunoc.electoral.partidos.core.SubmissionResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso ReviewCandidacy.
@Service
public class ReviewCandidacyUseCase {
    private final ReviewService service;

    public ReviewCandidacyUseCase(ReviewService service) {
        this.service = service;
    }

    @Transactional
    public SubmissionResult execute(ReviewCandidacyCommand input) {
        return service.candidate(input.id(), input.decision(), input.reason(), input.reviewer());
    }
}
