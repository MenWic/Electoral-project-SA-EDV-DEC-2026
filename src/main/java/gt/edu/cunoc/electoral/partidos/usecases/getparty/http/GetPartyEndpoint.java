package gt.edu.cunoc.electoral.partidos.usecases.getparty.http;

import gt.edu.cunoc.electoral.partidos.usecases.getparty.core.GetPartyQuery;
import gt.edu.cunoc.electoral.partidos.usecases.getparty.core.GetPartyUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// Contrato HTTP de GetParty.
@RestController
class GetPartyEndpoint {
    private final GetPartyUseCase useCase;

    GetPartyEndpoint(GetPartyUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/parties/{id}")
    public ResponseEntity<Object> execute(@PathVariable Long id, Authentication caller) {
        var input = new GetPartyQuery(id, Actor.optionalFrom(caller));
        Object result = useCase.execute(input);
        return ResponseEntity.ok(result);
    }
}
