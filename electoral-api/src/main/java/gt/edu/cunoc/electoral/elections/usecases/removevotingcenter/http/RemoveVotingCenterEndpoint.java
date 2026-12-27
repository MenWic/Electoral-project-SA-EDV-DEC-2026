package gt.edu.cunoc.electoral.elections.usecases.removevotingcenter.http;

import gt.edu.cunoc.electoral.elections.usecases.removevotingcenter.core.RemoveVotingCenterCommand;
import gt.edu.cunoc.electoral.elections.usecases.removevotingcenter.core.RemoveVotingCenterUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// REPR: eliminar un centro responde 204 sin cuerpo
@RestController
@Tag(name = "Centros y mesas")
class RemoveVotingCenterEndpoint {
    private final RemoveVotingCenterUseCase useCase;

    RemoveVotingCenterEndpoint(RemoveVotingCenterUseCase useCase) {
        this.useCase = useCase;
    }

    @DeleteMapping("/api/v1/elections/{electionCode}/centers/{centerCode}")
    @Operation(summary = "Eliminar centro", description = "Elimina el centro y sus mesas; solo en CONFIGURACION.")
    @ApiResponse(responseCode = "204", description = "Centro eliminado con sus mesas")
    @SecurityRequirement(name = "bearer")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> remove(@PathVariable String electionCode, @PathVariable String centerCode) {
        useCase.execute(new RemoveVotingCenterCommand(electionCode, centerCode));
        return ResponseEntity.noContent().build();
    }
}
