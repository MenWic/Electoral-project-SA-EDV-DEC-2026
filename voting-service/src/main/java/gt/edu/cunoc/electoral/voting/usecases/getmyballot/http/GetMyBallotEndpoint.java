package gt.edu.cunoc.electoral.voting.usecases.getmyballot.http;

import gt.edu.cunoc.electoral.shared.security.Actor;
import gt.edu.cunoc.electoral.voting.usecases.getmyballot.core.GetMyBallotQuery;
import gt.edu.cunoc.electoral.voting.usecases.getmyballot.core.GetMyBallotUseCase;
import gt.edu.cunoc.electoral.voting.usecases.getmyballot.core.MyBallotResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// REPR: la papeleta del ciudadano autenticado, sacada del token y de su empadronamiento
@RestController
@Tag(name = "Votación")
class GetMyBallotEndpoint {
    private final GetMyBallotUseCase useCase;

    GetMyBallotEndpoint(GetMyBallotUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/elections/{electionCode}/ballot")
    @Operation(summary = "Mi papeleta",
            description = "Candidaturas presidenciales y de alcaldía de mi municipio asignado. En cada cargo también "
                    + "se puede votar en blanco.")
    @ApiResponse(responseCode = "200", description = "Papeleta de mi municipio")
    @ApiResponse(responseCode = "404", description = "La elección no existe")
    @ApiResponse(responseCode = "422", description = "No está empadronado")
    @SecurityRequirement(name = "bearer")
    @PreAuthorize("hasRole('CITIZEN')")
    public MyBallotResponse myBallot(
            @Parameter(description = "Código de la elección", example = "GT-2027") @PathVariable String electionCode,
            Authentication authentication) {
        MyBallotResult result = useCase.execute(new GetMyBallotQuery(electionCode,
                Actor.from(authentication).accountId()));
        return new MyBallotResponse(result.electionCode(), result.municipalityCode(), toResponse(result.presidency()),
                toResponse(result.mayor()));
    }

    private static List<BallotOptionResponse> toResponse(List<MyBallotResult.Option> options) {
        return options.stream()
                .map(option -> new BallotOptionResponse(option.optionId(), option.candidateNames(), option.partyName(),
                        option.partyAcronym()))
                .toList();
    }

    private record MyBallotResponse(
            @Schema(description = "Código de la elección", example = "GT-2027") String electionCode,
            @Schema(description = "Municipio donde vota el ciudadano", example = "0901") String municipalityCode,
            @Schema(description = "Opciones para PRESIDENCIA") List<BallotOptionResponse> presidency,
            @Schema(description = "Opciones para ALCALDIA") List<BallotOptionResponse> mayor) {
    }

    private record BallotOptionResponse(
            @Schema(description = "Id de la opción; se envía al votar", example = "12") Long optionId,
            @Schema(description = "Nombre completo del candidato según RENAP", example = "Ana López")
            String candidateNames,
            @Schema(description = "Partido que postula", example = "Partido Azul") String partyName,
            @Schema(description = "Siglas del partido", example = "PAZ") String partyAcronym) {
    }
}
