package gt.edu.cunoc.electoral.voting.usecases.getresults.http;

import gt.edu.cunoc.electoral.voting.domain.ScopeResult;
import gt.edu.cunoc.electoral.voting.usecases.getresults.core.GetResultsQuery;
import gt.edu.cunoc.electoral.voting.usecases.getresults.core.GetResultsUseCase;
import gt.edu.cunoc.electoral.voting.usecases.getresults.core.ResultsReport;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// REPR: resultados en JSON. El mismo recurso responde PDF con Accept: application/pdf (definitivos)
@RestController
@Tag(name = "Resultados")
class GetResultsEndpoint {
    private final GetResultsUseCase useCase;

    GetResultsEndpoint(GetResultsUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping(value = "/api/v1/elections/{electionCode}/results", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Resultados",
            description = "Votos por candidatura, en blanco, totales y porcentajes (2 decimales, sobre las papeletas "
                    + "del ámbito). Presidencia nacional, departamental y municipal; alcaldía municipal. "
                    + "Públicos tras los preliminares; publicationStatus indica PRELIMINAR o DEFINITIVO.")
    @ApiResponse(responseCode = "200", description = "Resultados por ámbito", content = @Content(
            mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ResultsResponse.class)))
    @ApiResponse(responseCode = "404", description = "La elección no existe")
    @ApiResponse(responseCode = "409", description = "Todavía no hay resultados publicados")
    public ResultsResponse results(
            @Parameter(description = "Código de la elección", example = "GT-2027") @PathVariable String electionCode) {
        ResultsReport report = useCase.execute(new GetResultsQuery(electionCode));
        var results = report.results();
        return new ResultsResponse(report.electionCode(), report.publicationStatus(),
                new PresidencyResponse(toResponse(results.presidencyNational()),
                        results.presidencyByDepartment().stream().map(GetResultsEndpoint::toResponse).toList(),
                        results.presidencyByMunicipality().stream().map(GetResultsEndpoint::toResponse).toList()),
                new MayorResponse(results.mayorByMunicipality().stream().map(GetResultsEndpoint::toResponse).toList()));
    }

    private static ResultsScopeResponse toResponse(ScopeResult scope) {
        return new ResultsScopeResponse(scope.scopeCode(), scope.totalBallots(), scope.options().stream()
                .map(option -> new ResultsOptionResponse(option.candidacyId(), option.candidateNames(),
                        option.partyName(), option.partyAcronym(), option.votes(), option.percentage()))
                .toList(), new BlankResponse(scope.blankVotes(), scope.blankPercentage()));
    }

    private record ResultsResponse(
            @Schema(description = "Código de la elección", example = "GT-2027") String electionCode,
            @Schema(description = "PRELIMINAR o DEFINITIVO", example = "PRELIMINAR") String publicationStatus,
            @Schema(description = "Presidencia por ámbito") PresidencyResponse presidency,
            @Schema(description = "Alcaldías por municipio") MayorResponse mayor) {
    }

    private record PresidencyResponse(
            @Schema(description = "Total nacional") ResultsScopeResponse national,
            @Schema(description = "Un resultado por departamento") List<ResultsScopeResponse> departments,
            @Schema(description = "Un resultado por municipio") List<ResultsScopeResponse> municipalities) {
    }

    private record MayorResponse(
            @Schema(description = "Un resultado por municipio") List<ResultsScopeResponse> municipalities) {
    }

    private record ResultsScopeResponse(
            @Schema(description = "GT (nacional), departamento o municipio", example = "0101") String scopeCode,
            @Schema(description = "Papeletas del ámbito, incluidas las blancas", example = "87") long totalBallots,
            @Schema(description = "Votos por candidatura, también las que tienen cero")
            List<ResultsOptionResponse> options,
            @Schema(description = "Votos en blanco") BlankResponse blank) {
    }

    private record ResultsOptionResponse(
            @Schema(description = "Id de la candidatura", example = "12") Long candidacyId,
            @Schema(description = "Nombre completo del candidato según RENAP", example = "Ana López")
            String candidateNames,
            @Schema(description = "Partido que postula", example = "Partido Azul") String partyName,
            @Schema(description = "Siglas del partido", example = "PAZ") String partyAcronym,
            @Schema(description = "Votos obtenidos", example = "50") long votes,
            @Schema(description = "Porcentaje sobre las papeletas del ámbito", example = "57.47")
            BigDecimal percentage) {
    }

    private record BlankResponse(
            @Schema(description = "Votos en blanco", example = "5") long votes,
            @Schema(description = "Porcentaje sobre las papeletas del ámbito", example = "5.75")
            BigDecimal percentage) {
    }
}
