package gt.edu.cunoc.electoral.partidos.usecases.registercandidacy.http;

import gt.edu.cunoc.electoral.partidos.core.readmodel.RequestStatus;
import gt.edu.cunoc.electoral.partidos.domain.Position;
import gt.edu.cunoc.electoral.partidos.usecases.registercandidacy.core.RegisterCandidacyCommand;
import gt.edu.cunoc.electoral.partidos.usecases.registercandidacy.core.RegisterCandidacyUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import gt.edu.cunoc.electoral.shared.values.Cui;
import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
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

// REPR: postular candidato con multipart; los archivos pasan al caso de uso como bytes
@RestController
@Tag(name = "Partidos y candidaturas")
class RegisterCandidacyEndpoint {
    private final RegisterCandidacyUseCase useCase;

    RegisterCandidacyEndpoint(RegisterCandidacyUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping(path = "/api/v1/elections/{electionCode}/candidacies",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('CITIZEN')")
    @SecurityRequirement(name = "bearer")
    @Operation(summary = "Postular candidato", description = "El representante de un partido APROBADO postula "
            + "presidencia o alcaldía (con municipio). El candidato debe existir en RENAP, estar habilitado y ser "
            + "mayor de edad el día de la jornada. La alcaldía exige centros en el municipio.")
    @ApiResponse(responseCode = "201", description = "Candidatura presentada y pendiente de revisión")
    @ApiResponse(responseCode = "404", description = "La elección no existe")
    @ApiResponse(responseCode = "409", description = "Fuera de plazo o cargo ya postulado")
    @ApiResponse(responseCode = "413", description = "Archivo demasiado grande")
    @ApiResponse(responseCode = "422", description = "Partido sin aprobar, candidato no elegible, municipio "
            + "sin centros o archivo de otro tipo")
    @ApiResponse(responseCode = "503", description = "RENAP o almacenamiento no disponible")
    public ResponseEntity<RegisterCandidacyResponse> register(
            @Parameter(description = "Código de la elección", example = "GT-2027") @PathVariable String electionCode,
            @Valid @ModelAttribute RegisterCandidacyRequest request,
            Authentication caller) throws IOException {
        RequestStatus result = useCase.execute(RegisterCandidacyWebMapper.toCommand(electionCode, request, caller));
        return ResponseEntity.created(URI.create("/api/v1/candidacies/" + result.id()))
                .body(new RegisterCandidacyResponse(result.id(), result.status().name()));
    }

    private record RegisterCandidacyRequest(
            @Schema(description = "CUI del candidato, 13 dígitos", example = "1234567890101")
            @NotNull(message = "Indique el CUI") @Pattern(regexp = Cui.FORMAT, message = "Se requieren trece dígitos")
            String candidateCui,

            @Schema(description = "Cargo", example = "ALCALDIA")
            @NotNull(message = "Indique el cargo")
            Position position,

            @Schema(description = "Municipio RENAP, solo para alcaldía", example = "0101")
            @Pattern(regexp = MunicipalityCode.FORMAT, message = "Se requieren cuatro dígitos")
            String municipalityCode,

            @Schema(description = "Fotografía PNG o JPEG, hasta 2 MB")
            @NotNull(message = "La fotografía es obligatoria")
            MultipartFile photo,

            @Schema(description = "Documento legal en PDF, hasta 5 MB")
            @NotNull(message = "El documento legal es obligatorio")
            MultipartFile legalDocument) {
    }

    private record RegisterCandidacyResponse(
            @Schema(description = "Id de la candidatura", example = "31") Long id,
            @Schema(description = "Estado en que quedó la solicitud", example = "PENDIENTE") String status) {
    }

    private static final class RegisterCandidacyWebMapper {
        private RegisterCandidacyWebMapper() { }

        static RegisterCandidacyCommand toCommand(String electionCode, RegisterCandidacyRequest request,
                Authentication caller) throws IOException {
            return new RegisterCandidacyCommand(electionCode, Actor.from(caller), request.candidateCui(),
                    request.position(), request.municipalityCode(), request.photo().getBytes(),
                    request.legalDocument().getBytes());
        }
    }
}
