package gt.edu.cunoc.electoral.partidos.usecases.myrequests.http;

import gt.edu.cunoc.electoral.partidos.core.readmodel.OwnRequests;
import gt.edu.cunoc.electoral.partidos.usecases.myrequests.core.MyRequestsQuery;
import gt.edu.cunoc.electoral.partidos.usecases.myrequests.core.MyRequestsUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// Contrato HTTP de MyRequests.
@RestController
class MyRequestsEndpoint {
    private final MyRequestsUseCase useCase;

    MyRequestsEndpoint(MyRequestsUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/elections/{code}/my-requests")
    @PreAuthorize("hasRole('CITIZEN')")
    public ResponseEntity<OwnRequests> execute(@PathVariable String code, Authentication caller) {
        var input = new MyRequestsQuery(code, Actor.from(caller).accountId());
        OwnRequests result = useCase.execute(input);
        return ResponseEntity.ok(result);
    }
}
