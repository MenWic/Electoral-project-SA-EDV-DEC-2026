package gt.edu.cunoc.electoral.partidos.usecases.downloadpartydocument.http;

import gt.edu.cunoc.electoral.partidos.core.readmodel.FileContent;
import gt.edu.cunoc.electoral.partidos.usecases.downloadpartydocument.core.DownloadPartyDocumentQuery;
import gt.edu.cunoc.electoral.partidos.usecases.downloadpartydocument.core.DownloadPartyDocumentUseCase;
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
class DownloadPartyDocumentEndpoint {
    private final DownloadPartyDocumentUseCase useCase;

    DownloadPartyDocumentEndpoint(DownloadPartyDocumentUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/parties/{partyId}/legal-document")
    @PreAuthorize("permitAll()")
    @SecurityRequirement(name = "bearer")
    @Operation(summary = "Documento legal del partido",
            description = "Solo representante, revisores y administrador. Sin permiso responde 404.")
    @ApiResponse(responseCode = "200", description = "Contenido del archivo", content =
            @Content(mediaType = "application/pdf", schema = @Schema(type = "string", format = "binary")))
    @ApiResponse(responseCode = "401", description = "Sin token válido: el Gateway lo exige en esta ruta")
    @ApiResponse(responseCode = "404", description = "No existe o no es visible para quien consulta")
    @ApiResponse(responseCode = "503", description = "Almacenamiento no disponible")
    public ResponseEntity<byte[]> download(
            @Parameter(description = "Id del partido", example = "12") @PathVariable Long partyId,
            Authentication caller) {
        FileContent file = useCase.execute(new DownloadPartyDocumentQuery(partyId, Actor.optionalFrom(caller)));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header("Cache-Control", "private, no-store")
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=documento.pdf")
                .body(file.bytes());
    }
}
