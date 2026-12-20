package gt.edu.cunoc.electoral.padron.usecases.enroll.http;

import gt.edu.cunoc.electoral.padron.usecases.enroll.core.EnrollCommand;
import gt.edu.cunoc.electoral.padron.usecases.enroll.core.EnrollResult;
import gt.edu.cunoc.electoral.padron.usecases.enroll.core.EnrollUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

// REPR: el ciudadano se empadrona a sí mismo; no hay cuerpo porque todo sale del token y de RENAP.
@RestController
class EnrollEndpoint {
    private final EnrollUseCase useCase;

    EnrollEndpoint(EnrollUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping("/api/v1/elections/{electionCode}/enrollments")
    @PreAuthorize("hasRole('CITIZEN')")
    public ResponseEntity<EnrollResponse> enroll(@PathVariable String electionCode, Authentication authentication) {
        Actor actor = Actor.from(authentication);
        EnrollResult result = useCase.execute(new EnrollCommand(electionCode, actor.accountId(), actor.cui()));
        return ResponseEntity.created(URI.create("/api/v1/elections/" + result.electionCode() + "/enrollments/me"))
                .body(new EnrollResponse(result.municipalityCode(), result.centerCode(), result.centerName(),
                        result.centerAddress(), result.tableCode()));
    }

    private record EnrollResponse(String municipalityCode, String centerCode, String centerName,
            String centerAddress, String tableCode) {
    }
}
