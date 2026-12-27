package gt.edu.cunoc.electoral.elections.usecases.removevotingtable.http;

import gt.edu.cunoc.electoral.elections.usecases.removevotingtable.core.RemoveVotingTableCommand;
import gt.edu.cunoc.electoral.elections.usecases.removevotingtable.core.RemoveVotingTableUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// REPR: eliminar una mesa responde 204 sin cuerpo
@RestController
@Tag(name = "Centros y mesas")
class RemoveVotingTableEndpoint {
    private final RemoveVotingTableUseCase useCase;

    RemoveVotingTableEndpoint(RemoveVotingTableUseCase useCase) {
        this.useCase = useCase;
    }

    @DeleteMapping("/api/v1/elections/{electionCode}/centers/{centerCode}/tables/{tableCode}")
    @Operation(summary = "Eliminar mesa", description = "Solo en CONFIGURACION.")
    @ApiResponse(responseCode = "204", description = "Mesa eliminada")
    @ApiResponse(responseCode = "404", description = "La elección, el centro o la mesa no existe")
    @ApiResponse(responseCode = "409", description = "La elección ya no está en CONFIGURACION")
    @SecurityRequirement(name = "bearer")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> remove(
            @Parameter(description = "Código de la elección", example = "GT-2027") @PathVariable String electionCode,
            @Parameter(description = "Código del centro de votación", example = "C-0101-01")
            @PathVariable String centerCode,
            @Parameter(description = "Código de la mesa dentro de su centro", example = "M-01")
            @PathVariable String tableCode) {
        useCase.execute(new RemoveVotingTableCommand(electionCode, centerCode, tableCode));
        return ResponseEntity.noContent().build();
    }
}
