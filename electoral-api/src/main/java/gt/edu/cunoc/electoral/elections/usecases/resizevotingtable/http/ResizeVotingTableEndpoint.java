package gt.edu.cunoc.electoral.elections.usecases.resizevotingtable.http;

import gt.edu.cunoc.electoral.elections.usecases.resizevotingtable.core.ResizeVotingTableCommand;
import gt.edu.cunoc.electoral.elections.usecases.resizevotingtable.core.ResizeVotingTableResult;
import gt.edu.cunoc.electoral.elections.usecases.resizevotingtable.core.ResizeVotingTableUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// REPR: un Endpoint por operación; solo traduce HTTP y delega en el caso de uso
@RestController
@Tag(name = "Centros y mesas")
class ResizeVotingTableEndpoint {
    private final ResizeVotingTableUseCase useCase;

    ResizeVotingTableEndpoint(ResizeVotingTableUseCase useCase) {
        this.useCase = useCase;
    }

    @PutMapping("/api/v1/elections/{electionCode}/centers/{centerCode}/tables/{tableCode}")
    @Operation(summary = "Cambiar capacidad", description = "Solo en CONFIGURACION.")
    @ApiResponse(responseCode = "200", description = "Capacidad actualizada")
    @ApiResponse(responseCode = "404", description = "La elección, el centro o la mesa no existe")
    @ApiResponse(responseCode = "409", description = "La elección ya no está en CONFIGURACION")
    @SecurityRequirement(name = "bearer")
    @PreAuthorize("hasRole('ADMIN')")
    public ResizeVotingTableResponse resize(
            @Parameter(description = "Código de la elección", example = "GT-2027") @PathVariable String electionCode,
            @Parameter(description = "Código del centro de votación", example = "C-0101-01")
            @PathVariable String centerCode,
            @Parameter(description = "Código de la mesa dentro de su centro", example = "M-01")
            @PathVariable String tableCode,
            @Valid @RequestBody ResizeVotingTableRequest request) {
        ResizeVotingTableResult result = useCase.execute(
                new ResizeVotingTableCommand(electionCode, centerCode, tableCode, request.capacity()));
        return new ResizeVotingTableResponse(result.centerCode(), result.code(), result.capacity());
    }

    private record ResizeVotingTableRequest(
            @Schema(description = "Empadronados que admite la mesa", example = "300")
            @NotNull(message = "La capacidad es obligatoria")
            @Positive(message = "La capacidad debe ser mayor que cero")
            @Max(value = 10000, message = "La capacidad admite como máximo 10000")
            Integer capacity) {
    }

    private record ResizeVotingTableResponse(
            @Schema(description = "Código del centro de votación", example = "C-0101-01") String centerCode,
            @Schema(description = "Código de la mesa, único en su centro", example = "M-01") String code,
            @Schema(description = "Empadronados que admite la mesa", example = "300") int capacity) {
    }
}
