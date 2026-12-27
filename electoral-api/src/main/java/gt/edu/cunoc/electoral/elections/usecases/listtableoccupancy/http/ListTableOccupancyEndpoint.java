package gt.edu.cunoc.electoral.elections.usecases.listtableoccupancy.http;

import gt.edu.cunoc.electoral.elections.core.readmodel.TablePlacement;
import gt.edu.cunoc.electoral.elections.usecases.listtableoccupancy.core.ListTableOccupancyQuery;
import gt.edu.cunoc.electoral.elections.usecases.listtableoccupancy.core.ListTableOccupancyUseCase;
import io.swagger.v3.oas.annotations.Operation;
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
    @SecurityRequirement(name = "bearer")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ListTableOccupancyResponse> list(@PathVariable String electionCode,
            @RequestParam(required = false) String municipalityCode) {
        return useCase.execute(new ListTableOccupancyQuery(electionCode, municipalityCode)).stream()
                .map(ListTableOccupancyEndpoint::toResponse)
                .toList();
    }

    private static ListTableOccupancyResponse toResponse(TablePlacement table) {
        return new ListTableOccupancyResponse(table.municipalityCode(), table.centerCode(), table.centerName(),
                table.tableCode(), table.capacity(), table.occupied(), table.available());
    }

    private record ListTableOccupancyResponse(String municipalityCode, String centerCode, String centerName,
            String tableCode, int capacity, int occupied, int available) {
    }
}
