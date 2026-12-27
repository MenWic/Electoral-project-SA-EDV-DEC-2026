package gt.edu.cunoc.electoral.partidos.usecases.correctparty.http;

import gt.edu.cunoc.electoral.partidos.core.readmodel.RequestStatus;
import gt.edu.cunoc.electoral.partidos.usecases.correctparty.core.CorrectPartyCommand;
import gt.edu.cunoc.electoral.partidos.usecases.correctparty.core.CorrectPartyUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.io.IOException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

// REPR: corregir un partido OBSERVADO; los archivos que no se envían se conservan
@RestController
@Tag(name = "Partidos y candidaturas")
class CorrectPartyEndpoint {
    private final CorrectPartyUseCase useCase;

    CorrectPartyEndpoint(CorrectPartyUseCase useCase) {
        this.useCase = useCase;
    }

    @PutMapping(path = "/api/v1/parties/{partyId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('CITIZEN')")
    @SecurityRequirement(name = "bearer")
    @Operation(summary = "Corregir partido", description = "Solo el representante y solo con la solicitud "
            + "OBSERVADA. Vuelve a PENDIENTE. Logo y documento son opcionales: si no se envían se conservan.")
    @ApiResponse(responseCode = "200", description = "Corrección enviada a revisión")
    @ApiResponse(responseCode = "403", description = "No es el representante del partido")
    @ApiResponse(responseCode = "404", description = "El partido no existe")
    @ApiResponse(responseCode = "409", description = "La solicitud no está OBSERVADA, el plazo venció o el nombre o "
            + "las siglas están repetidos")
    @ApiResponse(responseCode = "413", description = "Archivo demasiado grande")
    @ApiResponse(responseCode = "422", description = "El archivo no es del tipo pedido")
    @ApiResponse(responseCode = "503", description = "Almacenamiento no disponible")
    public ResponseEntity<CorrectPartyResponse> correct(
            @Parameter(description = "Id del partido", example = "12") @PathVariable Long partyId,
            @Valid @ModelAttribute CorrectPartyRequest request,
            Authentication caller) throws IOException {
        RequestStatus result = useCase.execute(CorrectPartyWebMapper.toCommand(partyId, request, caller));
        return ResponseEntity.ok(new CorrectPartyResponse(result.id(), result.status().name()));
    }

    private record CorrectPartyRequest(
            @Schema(description = "Nombre del partido", example = "Partido Horizonte")
            @NotBlank(message = "Indique el nombre") @Size(max = 100, message = "Máximo 100 caracteres")
            String name,

            @Schema(description = "Siglas", example = "HZ")
            @NotBlank(message = "Indique las siglas") @Size(max = 10, message = "Máximo 10 caracteres")
            String acronym,

            @Schema(description = "Teléfono de contacto, 8 dígitos", example = "55551235")
            @NotNull(message = "Indique el teléfono")
            @Pattern(regexp = "[0-9]{8}", message = "Se requieren ocho dígitos")
            String phone,

            @Schema(description = "Nuevo logo PNG o JPEG (opcional)") MultipartFile logo,

            @Schema(description = "Nuevo documento legal en PDF (opcional)") MultipartFile legalDocument) {
    }

    private record CorrectPartyResponse(
            @Schema(description = "Id del partido", example = "12") Long id,
            @Schema(description = "Estado en que quedó la solicitud", example = "PENDIENTE") String status) {
    }

    private static final class CorrectPartyWebMapper {
        private CorrectPartyWebMapper() { }

        static CorrectPartyCommand toCommand(Long partyId, CorrectPartyRequest request, Authentication caller)
                throws IOException {
            return new CorrectPartyCommand(partyId, Actor.from(caller), request.name(), request.acronym(),
                    request.phone(), bytesOrNull(request.logo()), bytesOrNull(request.legalDocument()));
        }

        private static byte[] bytesOrNull(MultipartFile file) throws IOException {
            return file == null ? null : file.getBytes();
        }
    }
}
