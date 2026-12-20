package gt.edu.cunoc.electoral.partidos.usecases.reviewcandidacy.http;

import gt.edu.cunoc.electoral.partidos.core.SubmissionResult;
import gt.edu.cunoc.electoral.partidos.domain.Decision;
import gt.edu.cunoc.electoral.partidos.usecases.reviewcandidacy.core.ReviewCandidacyCommand;
import gt.edu.cunoc.electoral.partidos.usecases.reviewcandidacy.core.ReviewCandidacyUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// Contrato HTTP de ReviewCandidacy.
@RestController
class ReviewCandidacyEndpoint {
    private final ReviewCandidacyUseCase useCase;

    ReviewCandidacyEndpoint(ReviewCandidacyUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping("/api/v1/candidacies/{id}/reviews")
    @PreAuthorize("hasRole('REVIEWER')")
    public ResponseEntity<SubmissionResult> execute(@PathVariable Long id, @Valid @RequestBody Request request,
                Authentication caller) {
        var input = new ReviewCandidacyCommand(id, request.decision(), request.reason(),
                Actor.from(caller).accountId());
        SubmissionResult result = useCase.execute(input);
        return ResponseEntity.ok(result);
    }

    private record Request(@NotNull(message = "Indique una decisión") Decision decision, String reason) { }
}
