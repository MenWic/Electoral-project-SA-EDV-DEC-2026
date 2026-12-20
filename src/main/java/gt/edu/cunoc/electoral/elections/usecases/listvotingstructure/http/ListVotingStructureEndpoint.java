package gt.edu.cunoc.electoral.elections.usecases.listvotingstructure.http;

import gt.edu.cunoc.electoral.elections.core.readmodel.CenterStructure;
import gt.edu.cunoc.electoral.elections.usecases.listvotingstructure.core.ListVotingStructureQuery;
import gt.edu.cunoc.electoral.elections.usecases.listvotingstructure.core.ListVotingStructureUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// REPR: centros de la elección con sus mesas y capacidades (administrador)
@RestController
@Tag(name = "Centros y mesas")
class ListVotingStructureEndpoint {
    private final ListVotingStructureUseCase useCase;

    ListVotingStructureEndpoint(ListVotingStructureUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/elections/{electionCode}/centers")
    @Operation(summary = "Ver centros y mesas", 
            description = "Estructura de la elección con la capacidad de cada mesa.")
    @SecurityRequirement(name = "bearer")
    @PreAuthorize("hasRole('ADMIN')")
    public List<CenterResponse> list(@PathVariable String electionCode) {
        return useCase.execute(new ListVotingStructureQuery(electionCode)).stream()
                .map(ListVotingStructureEndpoint::toResponse).toList();
    }

    private static CenterResponse toResponse(CenterStructure center) {
        return new CenterResponse(center.code(), center.name(), center.address(), center.departmentCode(),
                center.municipalityCode(), center.capacity(), center.tables().stream()
                        .map(table -> new TableResponse(table.code(), table.capacity())).toList());
    }

    private record CenterResponse(String code, String name, String address, String departmentCode,
            String municipalityCode, int capacity, List<TableResponse> tables) {
    }

    private record TableResponse(String code, int capacity) {
    }
}
