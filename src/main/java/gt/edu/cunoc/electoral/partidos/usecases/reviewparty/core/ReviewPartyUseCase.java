package gt.edu.cunoc.electoral.partidos.usecases.reviewparty.core;

import gt.edu.cunoc.electoral.partidos.core.ReviewService;
import gt.edu.cunoc.electoral.partidos.core.SubmissionResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso ReviewParty.
@Service
public class ReviewPartyUseCase {
    private final ReviewService service;

    public ReviewPartyUseCase(ReviewService service) {
        this.service = service;
    }

    @Transactional
    public SubmissionResult execute(ReviewPartyCommand input) {
        return service.party(input.id(), input.decision(), input.reason(), input.reviewer());
    }
}
