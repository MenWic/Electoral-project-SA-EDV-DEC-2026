package gt.edu.cunoc.electoral.elections.usecases.getelection.http;

import gt.edu.cunoc.electoral.elections.core.readmodel.ElectionDetails;
import gt.edu.cunoc.electoral.elections.usecases.getelection.core.GetElectionQuery;
import gt.edu.cunoc.electoral.elections.usecases.getelection.core.GetElectionUseCase;
import gt.edu.cunoc.electoral.shared.time.GuatemalaTime;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.OffsetDateTime;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// REPR: consulta pública de una elección por su código
@RestController
@Tag(name = "Elecciones")
class GetElectionEndpoint {
    private final GetElectionUseCase useCase;

    GetElectionEndpoint(GetElectionUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/elections/{code}")
    @Operation(summary = "Ver elección", description = "Pública: estado y calendario.")
    @ApiResponse(responseCode = "200", description = "Estado y calendario")
    @ApiResponse(responseCode = "404", description = "La elección no existe")
    @PreAuthorize("permitAll()")
    public GetElectionResponse get(
            @Parameter(description = "Código de la elección", example = "GT-2027") @PathVariable String code) {
        return GetElectionWebMapper.toResponse(useCase.execute(new GetElectionQuery(code)));
    }

    private record GetElectionResponse(
            @Schema(description = "Código único de la elección", example = "GT-2027") String code,
            @Schema(description = "Nombre de la elección", example = "Elecciones generales 2027") String name,
            @Schema(description = "Estado: CONFIGURACION, PROGRAMADA, ABIERTA, CERRADA o PUBLICADA",
                    example = "CONFIGURACION")
            String status,
            @Schema(description = "Límite para inscribir partidos", example = "2027-01-15T18:00:00-06:00")
            OffsetDateTime partyDeadline,
            @Schema(description = "Límite para postular candidaturas", example = "2027-02-15T18:00:00-06:00")
            OffsetDateTime candidacyDeadline,
            @Schema(description = "Límite para empadronarse", example = "2027-05-31T18:00:00-06:00")
            OffsetDateTime enrollmentDeadline,
            @Schema(description = "Inicio de la jornada", example = "2027-06-20T07:00:00-06:00")
            OffsetDateTime startsAt,
            @Schema(description = "Cierre de la jornada", example = "2027-06-20T18:00:00-06:00")
            OffsetDateTime closesAt) {
    }

    // Traduce el modelo de lectura al contrato HTTP
    private static final class GetElectionWebMapper {
        private GetElectionWebMapper() { }

        static GetElectionResponse toResponse(ElectionDetails election) {
            return new GetElectionResponse(election.code(), election.name(), election.status(),
                    GuatemalaTime.toOffset(election.partyDeadline()),
                    GuatemalaTime.toOffset(election.candidacyDeadline()),
                    GuatemalaTime.toOffset(election.enrollmentDeadline()),
                    GuatemalaTime.toOffset(election.startsAt()), GuatemalaTime.toOffset(election.closesAt()));
        }
    }
}
