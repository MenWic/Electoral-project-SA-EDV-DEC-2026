package gt.edu.cunoc.electoral.elections.usecases.getoccupancysummary.http;

import gt.edu.cunoc.electoral.elections.core.readmodel.OccupancyFilter;
import gt.edu.cunoc.electoral.elections.core.readmodel.OccupancySummary;
import gt.edu.cunoc.electoral.elections.usecases.getoccupancysummary.core.GetOccupancySummaryQuery;
import gt.edu.cunoc.electoral.elections.usecases.getoccupancysummary.core.GetOccupancySummaryUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// REPR: ocupación interna para el reporte del padrón de enrollment-service
@RestController
@Tag(name = "Interno")
class GetOccupancySummaryEndpoint {
    private final GetOccupancySummaryUseCase useCase;

    GetOccupancySummaryEndpoint(GetOccupancySummaryUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/internal/v1/elections/{electionId}/occupancy")
    @Operation(summary = "Ocupación de una elección",
            description = "Solo enrollment-service. Lugares totales, ocupados y disponibles con filtros opcionales; "
                    + "un lugar reservado cuenta como ocupado.")
    @SecurityRequirement(name = "service")
    @PreAuthorize("hasRole('SERVICE')")
    public GetOccupancySummaryResponse get(@PathVariable Long electionId,
            @RequestParam(required = false) String departmentCode,
            @RequestParam(required = false) String municipalityCode,
            @RequestParam(required = false) String centerCode,
            @RequestParam(required = false) String tableCode) {
        var filter = new OccupancyFilter(departmentCode, municipalityCode, centerCode, tableCode);
        OccupancySummary summary = useCase.execute(new GetOccupancySummaryQuery(electionId, filter));
        return new GetOccupancySummaryResponse(summary.capacity(), summary.occupied(), summary.available());
    }

    private record GetOccupancySummaryResponse(
            @Schema(example = "300") long capacity,
            @Schema(example = "42") long occupied,
            @Schema(example = "258") long available) {
    }
}
