package gt.edu.cunoc.electoral.partidos.usecases.listparties.http;

import gt.edu.cunoc.electoral.partidos.core.readmodel.PartyView;
import gt.edu.cunoc.electoral.partidos.domain.ReviewStatus;
import gt.edu.cunoc.electoral.partidos.usecases.listparties.core.ListPartiesQuery;
import gt.edu.cunoc.electoral.partidos.usecases.listparties.core.ListPartiesUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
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
    @Operation(summary = "Listar partidos", description = "Sin token solo aparecen los APROBADOS. Revisores y "
            + "administrador pueden filtrar por cualquier estado.")
    public ResponseEntity<List<PartyResponse>> list(@PathVariable String electionCode,
            @Parameter(example = "PENDIENTE") @RequestParam(required = false) ReviewStatus status,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "La página empieza en 0") int page,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "Mínimo 1")
            @Max(value = 100, message = "Máximo 100") int size,
            Authentication caller) {
        var query = new ListPartiesQuery(electionCode, Actor.optionalFrom(caller), status, page, size);
        return ResponseEntity.ok(useCase.execute(query).stream().map(ListPartiesEndpoint::toResponse).toList());
    }

    private static PartyResponse toResponse(PartyView party) {
        return new PartyResponse(party.id(), party.name(), party.acronym(), party.phone(), party.status());
    }

    private record PartyResponse(
            @Schema(example = "12") Long id,
            @Schema(example = "Partido Horizonte") String name,
            @Schema(example = "HZ") String acronym,
            @Schema(example = "55551234") String phone,
            @Schema(example = "APROBADO") String status) {
    }
}
