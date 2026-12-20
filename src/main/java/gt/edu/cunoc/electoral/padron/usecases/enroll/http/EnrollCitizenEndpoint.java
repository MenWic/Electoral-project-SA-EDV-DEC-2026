package gt.edu.cunoc.electoral.padron.usecases.enroll.http;

import gt.edu.cunoc.electoral.padron.usecases.enroll.core.EnrollCitizenCommand;
import gt.edu.cunoc.electoral.padron.usecases.enroll.core.EnrollCitizenResult;
import gt.edu.cunoc.electoral.padron.usecases.enroll.core.EnrollCitizenUseCase;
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
class EnrollCitizenEndpoint {
    private final EnrollCitizenUseCase useCase;

    EnrollCitizenEndpoint(EnrollCitizenUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping("/api/v1/elections/{electionCode}/enrollments")
    @PreAuthorize("hasRole('CITIZEN')")
    public ResponseEntity<EnrollCitizenResponse> enroll(@PathVariable String electionCode, Authentication authentication) {
        Actor actor = Actor.from(authentication);
        EnrollCitizenResult result = useCase.execute(new EnrollCitizenCommand(electionCode, actor.accountId(), actor.cui()));
        return ResponseEntity.created(URI.create("/api/v1/elections/" + result.electionCode() + "/enrollments/me"))
                .body(new EnrollCitizenResponse(result.municipalityCode(), result.centerCode(), result.centerName(),
                        result.centerAddress(), result.tableCode()));
    }

    private record EnrollCitizenResponse(String municipalityCode, String centerCode, String centerName,
            String centerAddress, String tableCode) {
    }
}
