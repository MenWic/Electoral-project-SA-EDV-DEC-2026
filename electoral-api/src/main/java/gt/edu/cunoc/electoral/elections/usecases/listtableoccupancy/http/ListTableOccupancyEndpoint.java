package gt.edu.cunoc.electoral.elections.usecases.listtableoccupancy.http;

import gt.edu.cunoc.electoral.elections.core.readmodel.TablePlacement;
import gt.edu.cunoc.electoral.elections.usecases.listtableoccupancy.core.ListTableOccupancyQuery;
import gt.edu.cunoc.electoral.elections.usecases.listtableoccupancy.core.ListTableOccupancyUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// REPR: ocupación de cada mesa (capacidad, ocupados, disponibles), solo para administración
@RestController
@Tag(name = "Centros y mesas")
class ListTableOccupancyEndpoint {
    private final ListTableOccupancyUseCase useCase;

    ListTableOccupancyEndpoint(ListTableOccupancyUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/elections/{electionCode}/table-occupancy")
    @Operation(summary = "Ocupación de mesas", description = "Capacidad, ocupados y disponibles por mesa.")
    @ApiResponse(responseCode = "200", description = "Ocupación de cada mesa")
    @ApiResponse(responseCode = "404", description = "La elección no existe")
    @SecurityRequirement(name = "bearer")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ListTableOccupancyResponse> list(
            @Parameter(description = "Código de la elección", example = "GT-2027") @PathVariable String electionCode,
            @Parameter(description = "Municipio, código RENAP de 4 dígitos", example = "0101")
            @RequestParam(required = false) String municipalityCode) {
        return useCase.execute(new ListTableOccupancyQuery(electionCode, municipalityCode)).stream()
                .map(ListTableOccupancyEndpoint::toResponse)
                .toList();
    }

    private static ListTableOccupancyResponse toResponse(TablePlacement table) {
        return new ListTableOccupancyResponse(table.municipalityCode(), table.centerCode(), table.centerName(),
                table.tableCode(), table.capacity(), table.occupied(), table.available());
    }

    private record ListTableOccupancyResponse(
            @Schema(description = "Municipio, código RENAP de 4 dígitos", example = "0101") String municipalityCode,
            @Schema(description = "Código del centro de votación", example = "C-0101-01") String centerCode,
            @Schema(description = "Nombre del centro", example = "Escuela Oficial Urbana Mixta") String centerName,
            @Schema(description = "Código de la mesa dentro de su centro", example = "M-01") String tableCode,
            @Schema(description = "Lugares en total", example = "300") int capacity,
            @Schema(description = "Lugares ocupados, incluidas las reservas en curso", example = "42") int occupied,
            @Schema(description = "Lugares libres", example = "258") int available) {
    }
}
