package gt.edu.cunoc.electoral.partidos.usecases.downloadpartylogo.http;

import gt.edu.cunoc.electoral.partidos.core.readmodel.FileContent;
import gt.edu.cunoc.electoral.partidos.usecases.downloadpartylogo.core.DownloadPartyLogoQuery;
import gt.edu.cunoc.electoral.partidos.usecases.downloadpartylogo.core.DownloadPartyLogoUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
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
class DownloadPartyLogoEndpoint {
    private final DownloadPartyLogoUseCase useCase;

    DownloadPartyLogoEndpoint(DownloadPartyLogoUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/parties/{partyId}/logo")
    @PreAuthorize("permitAll()")
    @SecurityRequirement(name = "bearer")
    @Operation(summary = "Logo del partido",
            description = "Público si el partido está APROBADO. Sin permiso responde 404.")
    @ApiResponse(responseCode = "200", description = "Contenido del archivo", content = {
            @Content(mediaType = "image/png", schema = @Schema(type = "string", format = "binary")),
            @Content(mediaType = "image/jpeg", schema = @Schema(type = "string", format = "binary"))})
    @ApiResponse(responseCode = "404", description = "No existe o no es visible para quien consulta")
    @ApiResponse(responseCode = "503", description = "Almacenamiento no disponible")
    public ResponseEntity<byte[]> download(
            @Parameter(description = "Id del partido", example = "12") @PathVariable Long partyId,
            Authentication caller) {
        FileContent file = useCase.execute(new DownloadPartyLogoQuery(partyId, Actor.optionalFrom(caller)));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header("Cache-Control", "private, no-store")
                .body(file.bytes());
    }
}
