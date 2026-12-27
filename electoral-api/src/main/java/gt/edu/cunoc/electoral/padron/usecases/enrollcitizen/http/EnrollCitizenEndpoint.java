package gt.edu.cunoc.electoral.padron.usecases.enrollcitizen.http;

import gt.edu.cunoc.electoral.padron.usecases.enrollcitizen.core.EnrollCitizenCommand;
import gt.edu.cunoc.electoral.padron.usecases.enrollcitizen.core.EnrollCitizenResult;
import gt.edu.cunoc.electoral.padron.usecases.enrollcitizen.core.EnrollCitizenUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

// REPR: el ciudadano se empadrona a sí mismo; no hay cuerpo porque todo sale del token y de RENAP
@RestController
@Tag(name = "Padrón")
class EnrollCitizenEndpoint {
    private final EnrollCitizenUseCase useCase;

    EnrollCitizenEndpoint(EnrollCitizenUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping("/api/v1/elections/{electionCode}/enrollments")
    @Operation(summary = "Empadronarme", 
            description = "Asigna una mesa con cupo del municipio de residencia; solo en PROGRAMADA y antes del plazo.")
    @SecurityRequirement(name = "bearer")
    @PreAuthorize("hasRole('CITIZEN')")
    public ResponseEntity<EnrollCitizenResponse> enroll(@PathVariable String electionCode,
            Authentication authentication) {
        Actor actor = Actor.from(authentication);
        var command = new EnrollCitizenCommand(electionCode, actor.accountId(), actor.cui());
        EnrollCitizenResult result = useCase.execute(command);
        return ResponseEntity.created(URI.create("/api/v1/elections/" + result.electionCode() + "/enrollments/me"))
                .body(new EnrollCitizenResponse(result.municipalityCode(), result.centerCode(), result.centerName(),
                        result.centerAddress(), result.tableCode()));
    }

    private record EnrollCitizenResponse(String municipalityCode, String centerCode, String centerName,
            String centerAddress, String tableCode) {
    }
}
