package gt.edu.cunoc.electoral.elections.usecases.installvotingtable.http;

import gt.edu.cunoc.electoral.elections.usecases.installvotingtable.core.InstallVotingTableCommand;
import gt.edu.cunoc.electoral.elections.usecases.installvotingtable.core.InstallVotingTableResult;
import gt.edu.cunoc.electoral.elections.usecases.installvotingtable.core.InstallVotingTableUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// REPR: un Endpoint por operación; solo traduce HTTP y delega en el caso de uso
@RestController
@Tag(name = "Centros y mesas")
class InstallVotingTableEndpoint {
    private final InstallVotingTableUseCase useCase;

    InstallVotingTableEndpoint(InstallVotingTableUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping("/api/v1/elections/{electionCode}/centers/{centerCode}/tables")
    @Operation(summary = "Instalar mesa", description = "Agrega una mesa con su capacidad; solo en CONFIGURACION.")
    @ApiResponse(responseCode = "201", description = "Mesa instalada")
    @ApiResponse(responseCode = "404", description = "La elección o el centro no existe")
    @ApiResponse(responseCode = "409", description = "La elección ya no está en CONFIGURACION o el código está "
            + "repetido")
    @SecurityRequirement(name = "bearer")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<InstallVotingTableResponse> install(
            @Parameter(description = "Código de la elección", example = "GT-2027") @PathVariable String electionCode,
            @Parameter(description = "Código del centro de votación", example = "C-0101-01")
            @PathVariable String centerCode,
            @Valid @RequestBody InstallVotingTableRequest request) {
        InstallVotingTableResult result = useCase.execute(
                new InstallVotingTableCommand(electionCode, centerCode, request.code(), request.capacity()));
        URI location = URI.create("/api/v1/elections/" + electionCode + "/centers/" + result.centerCode()
                + "/tables/" + result.code());
        return ResponseEntity.created(location)
                .body(new InstallVotingTableResponse(result.centerCode(), result.code(), result.capacity()));
    }

    private record InstallVotingTableRequest(
            @Schema(description = "Código de la mesa, único en su centro", example = "M-01")
            @NotBlank(message = "El código es obligatorio")
            @Pattern(regexp = "[A-Za-z0-9-]{1,20}", message = "El código admite hasta 20 letras, números o guiones")
            String code,

            @Schema(description = "Empadronados que admite la mesa", example = "300")
            @NotNull(message = "La capacidad es obligatoria")
            @Positive(message = "La capacidad debe ser mayor que cero")
            @Max(value = 10000, message = "La capacidad admite como máximo 10000")
            Integer capacity) {
    }

    private record InstallVotingTableResponse(
            @Schema(description = "Código del centro de votación", example = "C-0101-01") String centerCode,
            @Schema(description = "Código de la mesa, único en su centro", example = "M-01") String code,
            @Schema(description = "Empadronados que admite la mesa", example = "300") int capacity) {
    }
}
