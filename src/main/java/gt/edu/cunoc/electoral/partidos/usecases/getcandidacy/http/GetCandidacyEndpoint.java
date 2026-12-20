package gt.edu.cunoc.electoral.partidos.usecases.getcandidacy.http;

import gt.edu.cunoc.electoral.partidos.usecases.getcandidacy.core.GetCandidacyQuery;
import gt.edu.cunoc.electoral.partidos.usecases.getcandidacy.core.GetCandidacyUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// Contrato HTTP de GetCandidacy.
@RestController
class GetCandidacyEndpoint {
    private final GetCandidacyUseCase useCase;

    GetCandidacyEndpoint(GetCandidacyUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/candidacies/{id}")
    public ResponseEntity<Object> execute(@PathVariable Long id, Authentication caller) {
        var input = new GetCandidacyQuery(id, Actor.optionalFrom(caller));
        Object result = useCase.execute(input);
        return ResponseEntity.ok(result);
    }
}
