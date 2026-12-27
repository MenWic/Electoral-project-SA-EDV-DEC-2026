package gt.edu.cunoc.electoral.voting.usecases.publishresults.http;

import gt.edu.cunoc.electoral.voting.usecases.publishresults.core.PublishResultsCommand;
import gt.edu.cunoc.electoral.voting.usecases.publishresults.core.PublishResultsResult;
import gt.edu.cunoc.electoral.voting.usecases.publishresults.core.PublishResultsUseCase;
import gt.edu.cunoc.electoral.voting.usecases.publishresults.core.ResultsRelease;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// REPR: publicar es un subrecurso POST de los resultados
@RestController
@Tag(name = "Resultados")
class PublishResultsEndpoint {
    private final PublishResultsUseCase useCase;

    PublishResultsEndpoint(PublishResultsUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping("/api/v1/elections/{electionCode}/results/publications")
    @Operation(summary = "Publicar resultados",
            description = "PRELIMINAR y después DEFINITIVO, con la elección CERRADA. Los definitivos llevan la "
                    + "elección a PUBLICADA unos segundos después.")
    @ApiResponse(responseCode = "200", description = "Resultados publicados")
    @ApiResponse(responseCode = "400", description = "Datos inválidos")
    @ApiResponse(responseCode = "404", description = "La elección no existe")
    @ApiResponse(responseCode = "409", description = "El estado de la elección no admite esta publicación")
    @SecurityRequirement(name = "bearer")
    @PreAuthorize("hasRole('ADMIN')")
    public PublishResultsResponse publish(
            @Parameter(description = "Código de la elección", example = "GT-2027") @PathVariable String electionCode,
            @Valid @RequestBody PublishResultsRequest request) {
        PublishResultsResult result = useCase.execute(new PublishResultsCommand(electionCode, request.status()));
        return new PublishResultsResponse(result.electionCode(), result.publicationStatus());
    }

    private record PublishResultsRequest(
            @Schema(description = "PRELIMINAR primero y DEFINITIVO después", example = "PRELIMINAR")
            @NotNull(message = "El estado es obligatorio: PRELIMINAR o DEFINITIVO")
            ResultsRelease status) {
    }

    private record PublishResultsResponse(
            @Schema(description = "Código de la elección", example = "GT-2027") String electionCode,
            @Schema(description = "PRELIMINAR o DEFINITIVO", example = "PRELIMINAR") String publicationStatus) {
    }
}
