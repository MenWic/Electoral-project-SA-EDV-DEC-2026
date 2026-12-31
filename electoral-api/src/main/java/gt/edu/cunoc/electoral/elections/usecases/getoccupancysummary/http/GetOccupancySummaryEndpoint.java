package gt.edu.cunoc.electoral.elections.usecases.getoccupancysummary.http;

import gt.edu.cunoc.electoral.elections.core.readmodel.OccupancyFilter;
import gt.edu.cunoc.electoral.elections.core.readmodel.OccupancySummary;
import gt.edu.cunoc.electoral.elections.usecases.getoccupancysummary.core.GetOccupancySummaryQuery;
import gt.edu.cunoc.electoral.elections.usecases.getoccupancysummary.core.GetOccupancySummaryUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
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
    @ApiResponse(responseCode = "200", description = "Totales de las mesas que cumplen los filtros")
    @ApiResponse(responseCode = "404", description = "La elección no existe")
    @SecurityRequirement(name = "service")
    @PreAuthorize("hasRole('SERVICE')")
    public GetOccupancySummaryResponse get(
            @Parameter(description = "Id interno de la elección", example = "2") @PathVariable Long electionId,
            @Parameter(description = "Departamento, código RENAP de 2 dígitos", example = "01")
            @RequestParam(required = false) String departmentCode,
            @Parameter(description = "Municipio, código RENAP de 4 dígitos", example = "0101")
            @RequestParam(required = false) String municipalityCode,
            @Parameter(description = "Código del centro de votación", example = "C-0101-01")
            @RequestParam(required = false) String centerCode,
            @Parameter(description = "Código de la mesa dentro de su centro", example = "M-01")
            @RequestParam(required = false) String tableCode) {
        var filter = new OccupancyFilter(departmentCode, municipalityCode, centerCode, tableCode);
        OccupancySummary summary = useCase.execute(new GetOccupancySummaryQuery(electionId, filter));
        return new GetOccupancySummaryResponse(summary.capacity(), summary.occupied(), summary.available());
    }

    private record GetOccupancySummaryResponse(
            @Schema(description = "Lugares en total", example = "300") long capacity,
            @Schema(description = "Lugares ocupados, incluidas las reservas en curso", example = "42") long occupied,
            @Schema(description = "Lugares libres", example = "258") long available) {
    }
}
