package gt.edu.cunoc.electoral.results.usecases.getparticipation.http;

import gt.edu.cunoc.electoral.results.domain.ParticipationScope;
import gt.edu.cunoc.electoral.results.usecases.getparticipation.core.GetParticipationQuery;
import gt.edu.cunoc.electoral.results.usecases.getparticipation.core.GetParticipationUseCase;
import gt.edu.cunoc.electoral.results.usecases.getparticipation.core.ParticipationResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// REPR: participación pública y anónima, desde la apertura de la elección
@RestController
@Tag(name = "Resultados")
class GetParticipationEndpoint {
    private final GetParticipationUseCase useCase;

    GetParticipationEndpoint(GetParticipationUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/elections/{electionCode}/participation")
    @Operation(summary = "Participación",
            description = "Empadronados, papeletas aceptadas, participación y abstención a nivel nacional, "
                    + "departamental y municipal. Pública desde ABIERTA; sin preferencias de voto.")
    public ParticipationResponse participation(@PathVariable String electionCode) {
        ParticipationResult result = useCase.execute(new GetParticipationQuery(electionCode));
        return new ParticipationResponse(result.electionCode(), result.electionStatus(),
                toResponse(result.report().national()), result.report().departments().stream()
                        .map(GetParticipationEndpoint::toResponse).toList(),
                result.report().municipalities().stream().map(GetParticipationEndpoint::toResponse).toList());
    }

    private static ScopeResponse toResponse(ParticipationScope scope) {
        return new ScopeResponse(scope.scopeCode(), scope.enrolled(), scope.ballots(), scope.participation(),
                scope.abstention());
    }

    private record ParticipationResponse(
            @Schema(example = "GT-2027") String electionCode,
            @Schema(example = "ABIERTA") String electionStatus,
            ScopeResponse national,
            List<ScopeResponse> departments,
            List<ScopeResponse> municipalities) {
    }

    private record ScopeResponse(
            @Schema(example = "0101", description = "GT (nacional), departamento o municipio") String scopeCode,
            @Schema(example = "120") long enrolled,
            @Schema(example = "87") long ballots,
            @Schema(example = "72.50") BigDecimal participation,
            @Schema(example = "27.50") BigDecimal abstention) {
    }
}
