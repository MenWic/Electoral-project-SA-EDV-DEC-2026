package gt.edu.cunoc.electoral.partidos.usecases.downloadcandidacydocument.http;

import gt.edu.cunoc.electoral.partidos.core.readmodel.FileContent;
import gt.edu.cunoc.electoral.partidos.usecases.downloadcandidacydocument.core.DownloadCandidacyDocumentQuery;
import gt.edu.cunoc.electoral.partidos.usecases.downloadcandidacydocument.core.DownloadCandidacyDocumentUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// REPR: descarga por la ruta del recurso; la clave en S3 nunca sale del backend
@RestController
@Tag(name = "Partidos y candidaturas")
class DownloadCandidacyDocumentEndpoint {
    private final DownloadCandidacyDocumentUseCase useCase;

    DownloadCandidacyDocumentEndpoint(DownloadCandidacyDocumentUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/candidacies/{candidacyId}/legal-document")
    @PreAuthorize("permitAll()")
    @SecurityRequirement(name = "bearer")
    @Operation(summary = "Documento legal de la candidatura",
            description = "Solo representante, revisores y administrador. Sin permiso responde 404.")
    @ApiResponse(responseCode = "200", description = "Contenido del archivo", content =
            @Content(mediaType = "application/pdf", schema = @Schema(type = "string", format = "binary")))
    @ApiResponse(responseCode = "401", description = "Sin token válido: el Gateway lo exige en esta ruta")
    @ApiResponse(responseCode = "404", description = "No existe o no es visible para quien consulta")
    @ApiResponse(responseCode = "503", description = "Almacenamiento no disponible")
    public ResponseEntity<byte[]> download(
            @Parameter(description = "Id de la candidatura", example = "31") @PathVariable Long candidacyId,
            Authentication caller) {
        FileContent file = useCase.execute(new DownloadCandidacyDocumentQuery(candidacyId, Actor.optionalFrom(caller)));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header("Cache-Control", "private, no-store")
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=documento.pdf")
                .body(file.bytes());
    }
}
