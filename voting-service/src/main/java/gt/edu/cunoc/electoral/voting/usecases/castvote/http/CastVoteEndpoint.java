package gt.edu.cunoc.electoral.voting.usecases.castvote.http;

import gt.edu.cunoc.electoral.shared.security.Actor;
import gt.edu.cunoc.electoral.voting.domain.Position;
import gt.edu.cunoc.electoral.voting.domain.Selection;
import gt.edu.cunoc.electoral.voting.usecases.castvote.core.CastVoteCommand;
import gt.edu.cunoc.electoral.voting.usecases.castvote.core.CastVoteUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// REPR: el ciudadano vota por sí mismo. Responde 201 sin cuerpo, sin Location y sin id de papeleta
@RestController
@Tag(name = "Votación")
class CastVoteEndpoint {
    private final CastVoteUseCase useCase;

    CastVoteEndpoint(CastVoteUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping("/api/v1/elections/{electionCode}/votes")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Votar",
            description = "Una selección por cargo (PRESIDENCIA y ALCALDIA): una opción de mi papeleta o voto en "
                    + "blanco. Solo en ABIERTA y antes del cierre; un segundo envío responde 409.")
    @ApiResponse(responseCode = "201", description = "Voto registrado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos")
    @ApiResponse(responseCode = "404", description = "La elección no existe")
    @ApiResponse(responseCode = "409", description = "Ya votó o la elección no admite votos")
    @ApiResponse(responseCode = "422", description = "No está empadronado o la papeleta no es válida")
    @SecurityRequirement(name = "bearer")
    @PreAuthorize("hasRole('CITIZEN')")
    public void vote(
            @Parameter(description = "Código de la elección", example = "GT-2027") @PathVariable String electionCode,
            @Valid @RequestBody CastVoteRequest request,
            Authentication authentication) {
        Actor actor = Actor.from(authentication);
        useCase.execute(new CastVoteCommand(electionCode, actor.accountId(),
                request.selections().stream().map(SelectionRequest::toSelection).toList()));
    }

    private record CastVoteRequest(
            @Schema(description = "Exactamente una selección por cargo", example = """
                    [{"position": "PRESIDENCIA", "optionId": 12}, {"position": "ALCALDIA", "blank": true}]""")
            @NotEmpty(message = "Las selecciones son obligatorias: una por cargo")
            List<@Valid @NotNull(message = "Una selección no puede ir vacía") SelectionRequest> selections) {
    }

    private record SelectionRequest(
            @Schema(description = "Cargo: PRESIDENCIA o ALCALDIA", example = "PRESIDENCIA")
            @NotNull(message = "El cargo es obligatorio: PRESIDENCIA o ALCALDIA")
            Position position,
            @Schema(description = "Id de la opción en mi papeleta; se omite si es voto en blanco", example = "12")
            Long optionId,
            @Schema(description = "true para votar en blanco en este cargo", example = "false") Boolean blank) {

        @AssertTrue(message = "Cada selección lleva una opción (optionId) o el voto en blanco (blank), no ambos")
        private boolean isOptionOrBlank() {
            return (optionId != null) != isBlank();
        }

        private Selection toSelection() {
            return isBlank() ? Selection.blank(position) : Selection.of(position, optionId);
        }

        private boolean isBlank() {
            return Boolean.TRUE.equals(blank);
        }
    }
}
