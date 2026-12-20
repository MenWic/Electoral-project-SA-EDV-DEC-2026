package gt.edu.cunoc.electoral.partidos.usecases.listparties.http;

import gt.edu.cunoc.electoral.partidos.core.readmodel.PartyView;
import gt.edu.cunoc.electoral.partidos.domain.ReviewStatus;
import gt.edu.cunoc.electoral.partidos.usecases.listparties.core.ListPartiesQuery;
import gt.edu.cunoc.electoral.partidos.usecases.listparties.core.ListPartiesUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Contrato HTTP de ListParties.
@RestController
class ListPartiesEndpoint {
    private final ListPartiesUseCase useCase;

    ListPartiesEndpoint(ListPartiesUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/elections/{code}/parties")
    public ResponseEntity<List<PartyView>> execute(@PathVariable String code, Authentication caller,
                @RequestParam(required = false) ReviewStatus status, @RequestParam(defaultValue = "0") int page,
                @RequestParam(defaultValue = "20") int size) {
        var input = new ListPartiesQuery(code, Actor.optionalFrom(caller), status, page, size);
        List<PartyView> result = useCase.execute(input);
        return ResponseEntity.ok(result);
    }
}
