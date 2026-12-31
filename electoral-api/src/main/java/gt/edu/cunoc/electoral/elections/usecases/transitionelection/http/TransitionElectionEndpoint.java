package gt.edu.cunoc.electoral.elections.usecases.transitionelection.http;

import gt.edu.cunoc.electoral.elections.usecases.transitionelection.core.ElectionTransition;
import gt.edu.cunoc.electoral.elections.usecases.transitionelection.core.TransitionElectionCommand;
import gt.edu.cunoc.electoral.elections.usecases.transitionelection.core.TransitionElectionResult;
import gt.edu.cunoc.electoral.elections.usecases.transitionelection.core.TransitionElectionUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// REPR: las transiciones son un subrecurso POST de la elección
@RestController
@Tag(name = "Elecciones")
class TransitionElectionEndpoint {
    private final TransitionElectionUseCase useCase;

    TransitionElectionEndpoint(TransitionElectionUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping("/api/v1/elections/{code}/transitions")
    @Operation(summary = "Cambiar estado",
            description = "SCHEDULE, OPEN o CLOSE según el calendario. SCHEDULE exige centros con mesas, una "
                    + "presidencial aprobada y una alcaldía aprobada por municipio con centros. La elección pasa a "
                    + "PUBLICADA cuando se publican sus resultados definitivos.")
    @ApiResponse(responseCode = "200", description = "Transición aplicada")
    @ApiResponse(responseCode = "404", description = "La elección no existe")
    @ApiResponse(responseCode = "409", description = "La transición no corresponde al estado o al calendario, o faltan "
            + "condiciones para programar")
    @SecurityRequirement(name = "bearer")
    @PreAuthorize("hasRole('ADMIN')")
    public TransitionElectionResponse transition(
            @Parameter(description = "Código de la elección", example = "GT-2027") @PathVariable String code,
            @Valid @RequestBody TransitionElectionRequest request) {
        TransitionElectionResult result = useCase.execute(new TransitionElectionCommand(code, request.action()));
        return new TransitionElectionResponse(result.code(), result.status());
    }

    private record TransitionElectionRequest(
            @Schema(description = "SCHEDULE programa, OPEN abre y CLOSE cierra", example = "SCHEDULE")
            @NotNull(message = "La acción es obligatoria: SCHEDULE, OPEN o CLOSE")
            ElectionTransition action) {
    }

    private record TransitionElectionResponse(
            @Schema(description = "Código de la elección", example = "GT-2027") String code,
            @Schema(description = "Estado al que pasó la elección", example = "PROGRAMADA") String status) {
    }
}
