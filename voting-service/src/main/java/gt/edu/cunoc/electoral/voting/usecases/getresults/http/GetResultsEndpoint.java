package gt.edu.cunoc.electoral.voting.usecases.getresults.http;

import gt.edu.cunoc.electoral.voting.domain.ScopeResult;
import gt.edu.cunoc.electoral.voting.usecases.getresults.core.GetResultsQuery;
import gt.edu.cunoc.electoral.voting.usecases.getresults.core.GetResultsUseCase;
import gt.edu.cunoc.electoral.voting.usecases.getresults.core.ResultsReport;
import io.swagger.v3.oas.annotations.Operation;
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
    public ResultsResponse results(@PathVariable String electionCode) {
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
            @Schema(example = "GT-2027") String electionCode,
            @Schema(example = "PRELIMINAR") String publicationStatus,
            PresidencyResponse presidency,
            MayorResponse mayor) {
    }

    private record PresidencyResponse(ResultsScopeResponse national, List<ResultsScopeResponse> departments,
            List<ResultsScopeResponse> municipalities) {
    }

    private record MayorResponse(List<ResultsScopeResponse> municipalities) {
    }

    private record ResultsScopeResponse(
            @Schema(example = "0101", description = "GT (nacional), departamento o municipio") String scopeCode,
            @Schema(example = "87") long totalBallots,
            List<ResultsOptionResponse> options,
            BlankResponse blank) {
    }

    private record ResultsOptionResponse(
            @Schema(example = "12") Long candidacyId,
            @Schema(example = "Ana López") String candidateNames,
            @Schema(example = "Partido Azul") String partyName,
            @Schema(example = "PAZ") String partyAcronym,
            @Schema(example = "50") long votes,
            @Schema(example = "57.47") BigDecimal percentage) {
    }

    private record BlankResponse(@Schema(example = "5") long votes, @Schema(example = "5.75") BigDecimal percentage) {
    }
}
