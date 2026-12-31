package gt.edu.cunoc.electoral.elections.usecases.listvotingstructure.http;

import gt.edu.cunoc.electoral.elections.core.readmodel.CenterStructure;
import gt.edu.cunoc.electoral.elections.usecases.listvotingstructure.core.ListVotingStructureQuery;
import gt.edu.cunoc.electoral.elections.usecases.listvotingstructure.core.ListVotingStructureUseCase;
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
    @ApiResponse(responseCode = "200", description = "Centros con sus mesas")
    @ApiResponse(responseCode = "404", description = "La elección no existe")
    @SecurityRequirement(name = "bearer")
    @PreAuthorize("hasRole('ADMIN')")
    public List<CenterResponse> list(
            @Parameter(description = "Código de la elección", example = "GT-2027") @PathVariable String electionCode) {
        return useCase.execute(new ListVotingStructureQuery(electionCode)).stream()
                .map(ListVotingStructureEndpoint::toResponse).toList();
    }

    private static CenterResponse toResponse(CenterStructure center) {
        return new CenterResponse(center.code(), center.name(), center.address(), center.departmentCode(),
                center.municipalityCode(), center.capacity(), center.tables().stream()
                        .map(table -> new TableResponse(table.code(), table.capacity())).toList());
    }

    private record CenterResponse(
            @Schema(description = "Código del centro, único en la elección", example = "C-0101-01") String code,
            @Schema(description = "Nombre del centro", example = "Escuela Oficial Urbana Mixta") String name,
            @Schema(description = "Dirección del centro", example = "5a avenida 10-20, zona 1") String address,
            @Schema(description = "Departamento, código RENAP de 2 dígitos", example = "01") String departmentCode,
            @Schema(description = "Municipio, código RENAP de 4 dígitos", example = "0101") String municipalityCode,
            @Schema(description = "Suma de la capacidad de sus mesas", example = "600") int capacity,
            @Schema(description = "Mesas del centro") List<TableResponse> tables) {
    }

    private record TableResponse(
            @Schema(description = "Código de la mesa, único en su centro", example = "M-01") String code,
            @Schema(description = "Empadronados que admite la mesa", example = "300") int capacity) {
    }
}
