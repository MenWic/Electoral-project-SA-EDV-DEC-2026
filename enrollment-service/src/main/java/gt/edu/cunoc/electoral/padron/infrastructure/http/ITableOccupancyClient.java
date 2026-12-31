package gt.edu.cunoc.electoral.padron.infrastructure.http;

import gt.edu.cunoc.electoral.padron.core.readmodel.TableOccupancy;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

// Ocupación de mesas que publica electoral-api; un filtro null no se envía
@HttpExchange("/internal/v1/elections")
interface ITableOccupancyClient {

    @GetExchange("/{electionId}/occupancy")
    TableOccupancy summaryOf(@PathVariable Long electionId,
            @RequestParam(required = false) String departmentCode,
            @RequestParam(required = false) String municipalityCode,
            @RequestParam(required = false) String centerCode,
            @RequestParam(required = false) String tableCode);
}
