package gt.edu.cunoc.electoral.padron.usecases.getmyenrollment.http;

import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentPlacement;
import gt.edu.cunoc.electoral.padron.usecases.getmyenrollment.core.GetMyEnrollmentQuery;
import gt.edu.cunoc.electoral.padron.usecases.getmyenrollment.core.GetMyEnrollmentUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import gt.edu.cunoc.electoral.shared.time.GuatemalaTime;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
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
    @ApiResponse(responseCode = "200", description = "Centro y mesa del ciudadano")
    @ApiResponse(responseCode = "404", description = "La elección no existe o el ciudadano no está empadronado")
    @SecurityRequirement(name = "bearer")
    @PreAuthorize("hasRole('CITIZEN')")
    public GetMyEnrollmentResponse get(
            @Parameter(description = "Código de la elección", example = "GT-2027") @PathVariable String electionCode,
            Authentication authentication) {
        EnrollmentPlacement placement = useCase.execute(
                new GetMyEnrollmentQuery(electionCode, Actor.from(authentication).accountId()));
        return new GetMyEnrollmentResponse(placement.municipalityCode(), placement.centerCode(), placement.centerName(),
                placement.centerAddress(), placement.tableCode(), GuatemalaTime.toOffset(placement.enrolledAt()));
    }

    private record GetMyEnrollmentResponse(
            @Schema(description = "Municipio, código RENAP de 4 dígitos", example = "0101") String municipalityCode,
            @Schema(description = "Código del centro de votación", example = "C-0101-01") String centerCode,
            @Schema(description = "Nombre del centro", example = "Escuela Oficial Urbana Mixta") String centerName,
            @Schema(description = "Dirección del centro", example = "5a avenida 10-20, zona 1") String centerAddress,
            @Schema(description = "Código de la mesa dentro de su centro", example = "M-01") String tableCode,
            @Schema(description = "Momento del empadronamiento, hora de Guatemala",
                    example = "2027-05-20T09:15:02-06:00")
            OffsetDateTime enrolledAt) {
    }
}
