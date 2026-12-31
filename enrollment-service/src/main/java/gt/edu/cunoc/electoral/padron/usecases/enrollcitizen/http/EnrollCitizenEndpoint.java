package gt.edu.cunoc.electoral.padron.usecases.enrollcitizen.http;

import gt.edu.cunoc.electoral.padron.usecases.enrollcitizen.core.EnrollCitizenCommand;
import gt.edu.cunoc.electoral.padron.usecases.enrollcitizen.core.EnrollCitizenResult;
import gt.edu.cunoc.electoral.padron.usecases.enrollcitizen.core.EnrollCitizenUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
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
            description = "Asigna una mesa con cupo del municipio de residencia; solo en PROGRAMADA y antes del plazo. "
                    + "Si no se completa, 503 y 504 traen requestId para consultar la solicitud.")
    @ApiResponse(responseCode = "201", description = "Empadronado, con su centro y su mesa")
    @ApiResponse(responseCode = "404", description = "La elección no existe")
    @ApiResponse(responseCode = "409", description = "Ya empadronado, solicitud en curso o fuera de plazo")
    @ApiResponse(responseCode = "422", description = "Ciudadano no elegible o municipio sin lugares")
    @ApiResponse(responseCode = "503", description = "No se realizó y no quedó ningún lugar ocupado")
    @ApiResponse(responseCode = "504", description = "No se completó y se está deshaciendo")
    @SecurityRequirement(name = "bearer")
    @PreAuthorize("hasRole('CITIZEN')")
    public ResponseEntity<EnrollCitizenResponse> enroll(
            @Parameter(description = "Código de la elección", example = "GT-2027") @PathVariable String electionCode,
            Authentication authentication) {
        Actor actor = Actor.from(authentication);
        var command = new EnrollCitizenCommand(electionCode, actor.accountId(), actor.cui());
        EnrollCitizenResult result = useCase.execute(command);
        return ResponseEntity.created(URI.create("/api/v1/elections/" + result.electionCode() + "/enrollments/me"))
                .body(new EnrollCitizenResponse(result.municipalityCode(), result.centerCode(), result.centerName(),
                        result.centerAddress(), result.tableCode()));
    }

    private record EnrollCitizenResponse(
            @Schema(description = "Municipio, código RENAP de 4 dígitos", example = "0101") String municipalityCode,
            @Schema(description = "Código del centro de votación", example = "C-0101-01") String centerCode,
            @Schema(description = "Nombre del centro", example = "Escuela Oficial Urbana Mixta") String centerName,
            @Schema(description = "Dirección del centro", example = "5a avenida 10-20, zona 1") String centerAddress,
            @Schema(description = "Código de la mesa dentro de su centro", example = "M-01") String tableCode) {
    }
}
