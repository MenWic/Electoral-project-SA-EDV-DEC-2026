package gt.edu.cunoc.electoral.padron.usecases.occupancy.http;

import gt.edu.cunoc.electoral.padron.core.readmodel.TableOccupancy;
import gt.edu.cunoc.electoral.padron.usecases.occupancy.core.TableOccupancyQuery;
import gt.edu.cunoc.electoral.padron.usecases.occupancy.core.TableOccupancyUseCase;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class TableOccupancyEndpoint {
    private final TableOccupancyUseCase useCase;

    TableOccupancyEndpoint(TableOccupancyUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/elections/{electionCode}/table-occupancy")
    @PreAuthorize("hasRole('ADMIN')")
    public List<TableOccupancyResponse> list(@PathVariable String electionCode,
            @RequestParam(required = false) String municipalityCode) {
        return useCase.execute(new TableOccupancyQuery(electionCode, municipalityCode)).stream()
                .map(TableOccupancyEndpoint::toResponse)
                .toList();
    }

    private static TableOccupancyResponse toResponse(TableOccupancy table) {
        return new TableOccupancyResponse(table.municipalityCode(), table.centerCode(), table.centerName(),
                table.tableCode(), table.capacity(), table.occupied(), table.available());
    }

    private record TableOccupancyResponse(String municipalityCode, String centerCode, String centerName,
            String tableCode, int capacity, int occupied, int available) {
    }
}
