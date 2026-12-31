package gt.edu.cunoc.electoral.elections.usecases.releaseseat.http;

import gt.edu.cunoc.electoral.elections.usecases.releaseseat.core.ReleaseSeatCommand;
import gt.edu.cunoc.electoral.elections.usecases.releaseseat.core.ReleaseSeatUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// REPR: compensación interna para enrollment-service; repetirla responde 204 sin liberar otro lugar
@RestController
@Tag(name = "Interno")
class ReleaseSeatEndpoint {
    private final ReleaseSeatUseCase useCase;

    ReleaseSeatEndpoint(ReleaseSeatUseCase useCase) {
        this.useCase = useCase;
    }

    @DeleteMapping("/internal/v1/seat-reservations/{sagaId}")
    @Operation(summary = "Liberar un lugar",
            description = "Solo enrollment-service. Se acepta en cualquier fase, repetida o antes de que llegue la "
                    + "reserva; en ese caso la reserva tardía se rechaza.")
    @ApiResponse(responseCode = "204", description = "Lugar libre")
    @SecurityRequirement(name = "service")
    @PreAuthorize("hasRole('SERVICE')")
    public ResponseEntity<Void> release(
            @Parameter(description = "Id de la SAGA de empadronamiento; identifica también la reserva",
                    example = "0f8c2b1e-6a4d-4c3b-9e57-1d2f3a4b5c6d")
            @PathVariable UUID sagaId) {
        useCase.execute(new ReleaseSeatCommand(sagaId));
        return ResponseEntity.noContent().build();
    }
}
