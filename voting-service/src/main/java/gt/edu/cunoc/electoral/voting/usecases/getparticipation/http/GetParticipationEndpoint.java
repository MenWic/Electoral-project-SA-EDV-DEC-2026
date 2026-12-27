package gt.edu.cunoc.electoral.voting.usecases.getparticipation.http;

import gt.edu.cunoc.electoral.voting.domain.ParticipationScope;
import gt.edu.cunoc.electoral.voting.usecases.getparticipation.core.GetParticipationQuery;
import gt.edu.cunoc.electoral.voting.usecases.getparticipation.core.GetParticipationUseCase;
import gt.edu.cunoc.electoral.voting.usecases.getparticipation.core.ParticipationResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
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
    @ApiResponse(responseCode = "200", description = "Participación por ámbito")
    @ApiResponse(responseCode = "404", description = "La elección no existe")
    @ApiResponse(responseCode = "409", description = "La elección todavía no abre")
    public ParticipationResponse participation(
            @Parameter(description = "Código de la elección", example = "GT-2027") @PathVariable String electionCode) {
        ParticipationResult result = useCase.execute(new GetParticipationQuery(electionCode));
        return new ParticipationResponse(result.electionCode(), result.electionStatus(),
                toResponse(result.report().national()), result.report().departments().stream()
                        .map(GetParticipationEndpoint::toResponse).toList(),
                result.report().municipalities().stream().map(GetParticipationEndpoint::toResponse).toList());
    }

    private static ParticipationScopeResponse toResponse(ParticipationScope scope) {
        return new ParticipationScopeResponse(scope.scopeCode(), scope.enrolled(), scope.ballots(),
                scope.participation(), scope.abstention());
    }

    private record ParticipationResponse(
            @Schema(description = "Código de la elección", example = "GT-2027") String electionCode,
            @Schema(description = "Estado de la elección", example = "ABIERTA") String electionStatus,
            @Schema(description = "Total nacional") ParticipationScopeResponse national,
            @Schema(description = "Participación por departamento") List<ParticipationScopeResponse> departments,
            @Schema(description = "Participación por municipio") List<ParticipationScopeResponse> municipalities) {
    }

    private record ParticipationScopeResponse(
            @Schema(description = "GT (nacional), departamento o municipio", example = "0101") String scopeCode,
            @Schema(description = "Empadronados del ámbito", example = "120") long enrolled,
            @Schema(description = "Papeletas aceptadas", example = "87") long ballots,
            @Schema(description = "Porcentaje de empadronados que votó", example = "72.50") BigDecimal participation,
            @Schema(description = "Porcentaje de empadronados que no votó", example = "27.50") BigDecimal abstention) {
    }
}
