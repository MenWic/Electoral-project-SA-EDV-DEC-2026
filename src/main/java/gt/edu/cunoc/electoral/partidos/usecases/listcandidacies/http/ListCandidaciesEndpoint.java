package gt.edu.cunoc.electoral.partidos.usecases.listcandidacies.http;

import gt.edu.cunoc.electoral.partidos.core.readmodel.CandidateView;
import gt.edu.cunoc.electoral.partidos.domain.Position;
import gt.edu.cunoc.electoral.partidos.domain.ReviewStatus;
import gt.edu.cunoc.electoral.partidos.usecases.listcandidacies.core.ListCandidaciesQuery;
import gt.edu.cunoc.electoral.partidos.usecases.listcandidacies.core.ListCandidaciesUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Contrato HTTP de ListCandidacies.
@RestController
class ListCandidaciesEndpoint {
    private final ListCandidaciesUseCase useCase;

    ListCandidaciesEndpoint(ListCandidaciesUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/elections/{code}/candidacies")
    public ResponseEntity<List<CandidateView>> execute(@PathVariable String code, Authentication caller,
                @RequestParam(required = false) ReviewStatus status, @RequestParam(required = false) Position
                position, @RequestParam(required = false) String municipalityCode, @RequestParam(defaultValue =
                "0") int page, @RequestParam(defaultValue = "20") int size) {
        var input = new ListCandidaciesQuery(code, Actor.optionalFrom(caller), status, position, municipalityCode,
                page, size);
        List<CandidateView> result = useCase.execute(input);
        return ResponseEntity.ok(result);
    }
}
