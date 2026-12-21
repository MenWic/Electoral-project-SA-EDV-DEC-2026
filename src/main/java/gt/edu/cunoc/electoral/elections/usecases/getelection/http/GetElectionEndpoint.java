package gt.edu.cunoc.electoral.elections.usecases.getelection.http;

import gt.edu.cunoc.electoral.elections.core.readmodel.ElectionDetails;
import gt.edu.cunoc.electoral.elections.usecases.getelection.core.GetElectionQuery;
import gt.edu.cunoc.electoral.elections.usecases.getelection.core.GetElectionUseCase;
import gt.edu.cunoc.electoral.shared.time.GuatemalaTime;
import io.swagger.v3.oas.annotations.Operation;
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
    @Operation(summary = "Ver elección", description = "Pública: estado, calendario y publicación de resultados.")
    @PreAuthorize("permitAll()")
    public GetElectionResponse get(@PathVariable String code) {
        return GetElectionWebMapper.toResponse(useCase.execute(new GetElectionQuery(code)));
    }

    private record GetElectionResponse(String code, String name, String status, OffsetDateTime partyDeadline,
            OffsetDateTime candidacyDeadline, OffsetDateTime enrollmentDeadline, OffsetDateTime startsAt,
            OffsetDateTime closesAt, String resultsPublication) {
    }

    // Traduce el modelo de lectura al contrato HTTP
    private static final class GetElectionWebMapper {
        private GetElectionWebMapper() { }

        static GetElectionResponse toResponse(ElectionDetails election) {
            return new GetElectionResponse(election.code(), election.name(), election.status(),
                    GuatemalaTime.toOffset(election.partyDeadline()),
                    GuatemalaTime.toOffset(election.candidacyDeadline()),
                    GuatemalaTime.toOffset(election.enrollmentDeadline()),
                    GuatemalaTime.toOffset(election.startsAt()), GuatemalaTime.toOffset(election.closesAt()),
                    election.resultsPublication());
        }
    }
}
