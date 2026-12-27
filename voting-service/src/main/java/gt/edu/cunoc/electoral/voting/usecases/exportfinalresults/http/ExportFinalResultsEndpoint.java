package gt.edu.cunoc.electoral.voting.usecases.exportfinalresults.http;

import gt.edu.cunoc.electoral.voting.usecases.exportfinalresults.core.ExportFinalResultsQuery;
import gt.edu.cunoc.electoral.voting.usecases.exportfinalresults.core.ExportFinalResultsUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// REPR: el mismo recurso de resultados, negociado por Accept: application/pdf, solo para los definitivos
@RestController
@Tag(name = "Resultados")
class ExportFinalResultsEndpoint {
    private final ExportFinalResultsUseCase useCase;

    ExportFinalResultsEndpoint(ExportFinalResultsUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping(value = "/api/v1/elections/{electionCode}/results", produces = MediaType.APPLICATION_PDF_VALUE)
    @Operation(summary = "Resultados definitivos en PDF",
            description = "Con Accept: application/pdf. Solo con la elección PUBLICADA.")
    @ApiResponse(responseCode = "200", description = "PDF de los resultados definitivos", content = @Content(
            mediaType = MediaType.APPLICATION_PDF_VALUE, schema = @Schema(type = "string", format = "binary")))
    @ApiResponse(responseCode = "404", description = "La elección no existe")
    @ApiResponse(responseCode = "409", description = "La elección no está publicada")
    public ResponseEntity<byte[]> export(
            @Parameter(description = "Código de la elección", example = "GT-2027") @PathVariable String electionCode) {
        byte[] pdf = useCase.execute(new ExportFinalResultsQuery(electionCode));
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename("resultados-" + electionCode + ".pdf").build().toString())
                .body(pdf);
    }
}
