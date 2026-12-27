package gt.edu.cunoc.electoral.partidos.usecases.listparties.http;

import gt.edu.cunoc.electoral.partidos.core.readmodel.PartyView;
import gt.edu.cunoc.electoral.partidos.domain.ReviewStatus;
import gt.edu.cunoc.electoral.partidos.usecases.listparties.core.ListPartiesQuery;
import gt.edu.cunoc.electoral.partidos.usecases.listparties.core.ListPartiesUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// REPR: listado paginado de partidos de una elección, ordenado por id
@RestController
@Tag(name = "Partidos y candidaturas")
class ListPartiesEndpoint {
    private final ListPartiesUseCase useCase;

    ListPartiesEndpoint(ListPartiesUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/elections/{electionCode}/parties")
    @PreAuthorize("permitAll()")
    @SecurityRequirement(name = "bearer")
    @Operation(summary = "Listar partidos", description = "Sin token solo aparecen los APROBADOS. Revisores y "
            + "administrador pueden filtrar por cualquier estado.")
    @ApiResponse(responseCode = "200", description = "Partidos de la página")
    @ApiResponse(responseCode = "403", description = "Solo revisores y administrador consultan otros estados")
    @ApiResponse(responseCode = "404", description = "La elección no existe")
    public ResponseEntity<List<PartyRow>> list(
            @Parameter(description = "Código de la elección", example = "GT-2027") @PathVariable String electionCode,
            @Parameter(description = "Estado; solo revisores y administrador ven otros además de APROBADO",
                    example = "PENDIENTE")
            @RequestParam(required = false) ReviewStatus status,
            @Parameter(description = "Página, desde 0")
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "La página empieza en 0") int page,
            @Parameter(description = "Elementos por página, de 1 a 100")
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "Mínimo 1")
            @Max(value = 100, message = "Máximo 100") int size,
            Authentication caller) {
        var query = new ListPartiesQuery(electionCode, Actor.optionalFrom(caller), status, page, size);
        return ResponseEntity.ok(useCase.execute(query).stream().map(ListPartiesEndpoint::toResponse).toList());
    }

    private static PartyRow toResponse(PartyView party) {
        return new PartyRow(party.id(), party.name(), party.acronym(), party.phone(), party.status());
    }

    private record PartyRow(
            @Schema(description = "Id del partido", example = "12") Long id,
            @Schema(description = "Nombre del partido", example = "Partido Horizonte") String name,
            @Schema(description = "Siglas del partido", example = "HZ") String acronym,
            @Schema(description = "Teléfono de contacto, 8 dígitos", example = "55551234") String phone,
            @Schema(description = "Estado: PENDIENTE, OBSERVADO, APROBADO o RECHAZADO", example = "APROBADO")
            String status) {
    }
}
