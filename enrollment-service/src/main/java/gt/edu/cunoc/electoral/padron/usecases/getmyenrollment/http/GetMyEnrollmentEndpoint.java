package gt.edu.cunoc.electoral.padron.usecases.getmyenrollment.http;

import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentPlacement;
import gt.edu.cunoc.electoral.padron.usecases.getmyenrollment.core.GetMyEnrollmentQuery;
import gt.edu.cunoc.electoral.padron.usecases.getmyenrollment.core.GetMyEnrollmentUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import gt.edu.cunoc.electoral.shared.time.GuatemalaTime;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.OffsetDateTime;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// REPR: el ciudadano consulta su propio centro y mesa; la cuenta sale del token
@RestController
@Tag(name = "Padrón")
class GetMyEnrollmentEndpoint {
    private final GetMyEnrollmentUseCase useCase;

    GetMyEnrollmentEndpoint(GetMyEnrollmentUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/elections/{electionCode}/enrollments/me")
    @Operation(summary = "Mi mesa", description = "Centro y mesa asignados al ciudadano.")
    @SecurityRequirement(name = "bearer")
    @PreAuthorize("hasRole('CITIZEN')")
    public GetMyEnrollmentResponse get(@PathVariable String electionCode, Authentication authentication) {
        EnrollmentPlacement placement = useCase.execute(
                new GetMyEnrollmentQuery(electionCode, Actor.from(authentication).accountId()));
        return new GetMyEnrollmentResponse(placement.municipalityCode(), placement.centerCode(), placement.centerName(),
                placement.centerAddress(), placement.tableCode(), GuatemalaTime.toOffset(placement.enrolledAt()));
    }

    private record GetMyEnrollmentResponse(String municipalityCode, String centerCode, String centerName,
            String centerAddress, String tableCode, OffsetDateTime enrolledAt) {
    }
}
