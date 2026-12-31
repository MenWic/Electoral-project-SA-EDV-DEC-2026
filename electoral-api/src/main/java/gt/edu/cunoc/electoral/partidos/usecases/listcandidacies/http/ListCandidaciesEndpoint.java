package gt.edu.cunoc.electoral.partidos.usecases.listcandidacies.http;

import gt.edu.cunoc.electoral.partidos.core.readmodel.CandidacyView;
import gt.edu.cunoc.electoral.partidos.domain.Position;
import gt.edu.cunoc.electoral.partidos.domain.ReviewStatus;
import gt.edu.cunoc.electoral.partidos.usecases.listcandidacies.core.ListCandidaciesQuery;
import gt.edu.cunoc.electoral.partidos.usecases.listcandidacies.core.ListCandidaciesUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// REPR: listado paginado de candidaturas por cargo y municipio, sin CUI ni fecha de nacimiento
@RestController
@Tag(name = "Partidos y candidaturas")
class ListCandidaciesEndpoint {
    private final ListCandidaciesUseCase useCase;

    ListCandidaciesEndpoint(ListCandidaciesUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/elections/{electionCode}/candidacies")
    @PreAuthorize("permitAll()")
    @SecurityRequirement(name = "bearer")
    @Operation(summary = "Listar candidaturas", description = "Sin token solo aparecen las APROBADAS. Revisores y "
            + "administrador pueden filtrar por cualquier estado.")
    @ApiResponse(responseCode = "200", description = "Candidaturas de la página")
    @ApiResponse(responseCode = "403", description = "Solo revisores y administrador consultan otros estados")
    @ApiResponse(responseCode = "404", description = "La elección no existe")
    public ResponseEntity<List<CandidacyRow>> list(
            @Parameter(description = "Código de la elección", example = "GT-2027") @PathVariable String electionCode,
            @Parameter(description = "Estado; solo revisores y administrador ven otros además de APROBADO",
                    example = "APROBADO")
            @RequestParam(required = false) ReviewStatus status,
            @Parameter(description = "Cargo", example = "ALCALDIA") @RequestParam(required = false) Position position,
            @Parameter(description = "Municipio, código RENAP de 4 dígitos", example = "0101")
            @RequestParam(required = false)
            @Pattern(regexp = MunicipalityCode.FORMAT, message = "El municipio es un código de 4 dígitos")
            String municipalityCode,
            @Parameter(description = "Página, desde 0")
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "La página empieza en 0") int page,
            @Parameter(description = "Elementos por página, de 1 a 100")
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "Mínimo 1")
            @Max(value = 100, message = "Máximo 100") int size,
            Authentication caller) {
        var query = new ListCandidaciesQuery(electionCode, Actor.optionalFrom(caller), status, position,
                municipalityCode, page, size);
        return ResponseEntity.ok(useCase.execute(query).stream().map(ListCandidaciesEndpoint::toResponse).toList());
    }

    private static CandidacyRow toResponse(CandidacyView candidacy) {
        return new CandidacyRow(candidacy.id(), candidacy.partyId(), candidacy.candidateNames(),
                candidacy.position(), candidacy.municipalityCode(), candidacy.status());
    }

    private record CandidacyRow(
            @Schema(description = "Id de la candidatura", example = "31") Long id,
            @Schema(description = "Partido que postula", example = "12") Long partyId,
            @Schema(description = "Nombre completo del candidato según RENAP", example = "Ana Lucía Pérez López")
            String candidateNames,
            @Schema(description = "Cargo: PRESIDENCIA o ALCALDIA", example = "ALCALDIA") String position,
            @Schema(description = "Municipio de la alcaldía; vacío para presidencia", example = "0101")
            String municipalityCode,
            @Schema(description = "Estado: PENDIENTE, OBSERVADO, APROBADO o RECHAZADO", example = "APROBADO")
            String status) {
    }
}
