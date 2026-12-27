package gt.edu.cunoc.electoral.partidos.usecases.reviewcandidacy.http;

import gt.edu.cunoc.electoral.partidos.core.readmodel.RequestStatus;
import gt.edu.cunoc.electoral.partidos.domain.Decision;
import gt.edu.cunoc.electoral.partidos.usecases.reviewcandidacy.core.ReviewCandidacyCommand;
import gt.edu.cunoc.electoral.partidos.usecases.reviewcandidacy.core.ReviewCandidacyUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// REPR: decisión del revisor sobre una candidatura PENDIENTE
@RestController
@Tag(name = "Partidos y candidaturas")
class ReviewCandidacyEndpoint {
    private final ReviewCandidacyUseCase useCase;

    ReviewCandidacyEndpoint(ReviewCandidacyUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping("/api/v1/candidacies/{candidacyId}/reviews")
    @PreAuthorize("hasRole('REVIEWER')")
    @SecurityRequirement(name = "bearer")
    @Operation(summary = "Revisar candidatura", description = "El revisor aprueba (APPROVE), observa (OBSERVE) o "
            + "rechaza (REJECT) una solicitud PENDIENTE. Observar y rechazar exigen motivo. Solo en CONFIGURACION.")
    @ApiResponse(responseCode = "200", description = "Decisión registrada en el historial")
    @ApiResponse(responseCode = "404", description = "La candidatura no existe")
    @ApiResponse(responseCode = "409", description = "La solicitud no está PENDIENTE o la elección ya no se configura")
    @ApiResponse(responseCode = "422", description = "Falta el motivo")
    public ResponseEntity<ReviewCandidacyResponse> review(
            @Parameter(description = "Id de la candidatura", example = "31") @PathVariable Long candidacyId,
            @Valid @RequestBody ReviewCandidacyRequest request,
            Authentication caller) {
        var command = new ReviewCandidacyCommand(candidacyId, request.decision(), request.reason(),
                Actor.from(caller).accountId());
        RequestStatus result = useCase.execute(command);
        return ResponseEntity.ok(new ReviewCandidacyResponse(result.id(), result.status().name()));
    }

    private record ReviewCandidacyRequest(
            @Schema(description = "Decisión", example = "OBSERVE")
            @NotNull(message = "Indique una decisión")
            Decision decision,

            @Schema(description = "Motivo, obligatorio al observar o rechazar", example = "La fotografía no es legible")
            @Size(max = 500, message = "Máximo 500 caracteres")
            String reason) {
    }

    private record ReviewCandidacyResponse(
            @Schema(description = "Id de la candidatura", example = "12") Long id,
            @Schema(description = "Estado en que quedó la solicitud", example = "OBSERVADO") String status) {
    }
}
