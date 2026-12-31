package gt.edu.cunoc.electoral.partidos.usecases.registerparty.http;

import gt.edu.cunoc.electoral.partidos.core.readmodel.RequestStatus;
import gt.edu.cunoc.electoral.partidos.usecases.registerparty.core.RegisterPartyCommand;
import gt.edu.cunoc.electoral.partidos.usecases.registerparty.core.RegisterPartyUseCase;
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
import java.net.URI;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

// REPR: inscribir partido con multipart; los archivos pasan al caso de uso como bytes
@RestController
@Tag(name = "Partidos y candidaturas")
class RegisterPartyEndpoint {
    private final RegisterPartyUseCase useCase;

    RegisterPartyEndpoint(RegisterPartyUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping(path = "/api/v1/elections/{electionCode}/parties", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('CITIZEN')")
    @SecurityRequirement(name = "bearer")
    @Operation(summary = "Inscribir partido", description = "Un ciudadano inscribe su partido con logo (PNG o JPEG, "
            + "hasta 2 MB) y documento legal (PDF, hasta 5 MB). Queda PENDIENTE. Solo en CONFIGURACION y antes del "
            + "plazo de inscripción de partidos.")
    @ApiResponse(responseCode = "201", description = "Partido inscrito y pendiente de revisión")
    @ApiResponse(responseCode = "404", description = "La elección no existe")
    @ApiResponse(responseCode = "409", description = "Fuera de plazo o nombre, siglas o representante repetidos")
    @ApiResponse(responseCode = "413", description = "Archivo demasiado grande")
    @ApiResponse(responseCode = "422", description = "El archivo no es del tipo pedido")
    @ApiResponse(responseCode = "503", description = "Almacenamiento no disponible")
    public ResponseEntity<RegisterPartyResponse> register(
            @Parameter(description = "Código de la elección", example = "GT-2027") @PathVariable String electionCode,
            @Valid @ModelAttribute RegisterPartyRequest request,
            Authentication caller) throws IOException {
        RequestStatus result = useCase.execute(RegisterPartyWebMapper.toCommand(electionCode, request, caller));
        return ResponseEntity.created(URI.create("/api/v1/parties/" + result.id()))
                .body(new RegisterPartyResponse(result.id(), result.status().name()));
    }

    private record RegisterPartyRequest(
            @Schema(description = "Nombre del partido", example = "Partido Horizonte")
            @NotBlank(message = "Indique el nombre") @Size(max = 100, message = "Máximo 100 caracteres")
            String name,

            @Schema(description = "Siglas", example = "HZ")
            @NotBlank(message = "Indique las siglas") @Size(max = 10, message = "Máximo 10 caracteres")
            String acronym,

            @Schema(description = "Teléfono de contacto, 8 dígitos", example = "55551234")
            @NotNull(message = "Indique el teléfono")
            @Pattern(regexp = "[0-9]{8}", message = "Se requieren ocho dígitos")
            String phone,

            @Schema(description = "Logo PNG o JPEG, hasta 2 MB")
            @NotNull(message = "El logo es obligatorio")
            MultipartFile logo,

            @Schema(description = "Documento legal en PDF, hasta 5 MB")
            @NotNull(message = "El documento legal es obligatorio")
            MultipartFile legalDocument) {
    }

    private record RegisterPartyResponse(
            @Schema(description = "Id del partido", example = "12") Long id,
            @Schema(description = "Estado en que quedó la solicitud", example = "PENDIENTE") String status) {
    }

    private static final class RegisterPartyWebMapper {
        private RegisterPartyWebMapper() { }

        static RegisterPartyCommand toCommand(String electionCode, RegisterPartyRequest request, Authentication caller)
                throws IOException {
            return new RegisterPartyCommand(electionCode, Actor.from(caller), request.name(), request.acronym(),
                    request.phone(), request.logo().getBytes(), request.legalDocument().getBytes());
        }
    }
}
