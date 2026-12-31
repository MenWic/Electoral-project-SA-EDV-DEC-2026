package gt.edu.cunoc.electoral.partidos.usecases.correctcandidacy.http;

import gt.edu.cunoc.electoral.partidos.core.readmodel.RequestStatus;
import gt.edu.cunoc.electoral.partidos.domain.Position;
import gt.edu.cunoc.electoral.partidos.usecases.correctcandidacy.core.CorrectCandidacyCommand;
import gt.edu.cunoc.electoral.partidos.usecases.correctcandidacy.core.CorrectCandidacyUseCase;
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
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

// REPR: corregir una candidatura OBSERVADA; los archivos que no se envían se conservan
@RestController
@Tag(name = "Partidos y candidaturas")
class CorrectCandidacyEndpoint {
    private final CorrectCandidacyUseCase useCase;

    CorrectCandidacyEndpoint(CorrectCandidacyUseCase useCase) {
        this.useCase = useCase;
    }

    @PutMapping(path = "/api/v1/candidacies/{candidacyId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('CITIZEN')")
    @SecurityRequirement(name = "bearer")
    @Operation(summary = "Corregir candidatura", description = "Solo el representante y solo con la candidatura "
            + "OBSERVADA. Se vuelve a validar el candidato en RENAP. Fotografía y documento son opcionales.")
    @ApiResponse(responseCode = "200", description = "Corrección enviada a revisión")
    @ApiResponse(responseCode = "403", description = "No es el representante del partido")
    @ApiResponse(responseCode = "404", description = "La candidatura no existe")
    @ApiResponse(responseCode = "409", description = "La candidatura no está OBSERVADA, el plazo venció o el cargo ya "
            + "está postulado")
    @ApiResponse(responseCode = "413", description = "Archivo demasiado grande")
    @ApiResponse(responseCode = "422", description = "Candidato no elegible, municipio sin centros o archivo de otro "
            + "tipo")
    @ApiResponse(responseCode = "503", description = "RENAP o almacenamiento no disponible")
    public ResponseEntity<CorrectCandidacyResponse> correct(
            @Parameter(description = "Id de la candidatura", example = "31") @PathVariable Long candidacyId,
            @Valid @ModelAttribute CorrectCandidacyRequest request,
            Authentication caller) throws IOException {
        RequestStatus result = useCase.execute(CorrectCandidacyWebMapper.toCommand(candidacyId, request, caller));
        return ResponseEntity.ok(new CorrectCandidacyResponse(result.id(), result.status().name()));
    }

    private record CorrectCandidacyRequest(
            @Schema(description = "CUI del candidato, 13 dígitos", example = "1234567890101")
            @NotNull(message = "Indique el CUI") @Pattern(regexp = Cui.FORMAT, message = "Se requieren trece dígitos")
            String candidateCui,

            @Schema(description = "Cargo", example = "PRESIDENCIA")
            @NotNull(message = "Indique el cargo")
            Position position,

            @Schema(description = "Municipio RENAP, solo para alcaldía", example = "0101")
            @Pattern(regexp = MunicipalityCode.FORMAT, message = "Se requieren cuatro dígitos")
            String municipalityCode,

            @Schema(description = "Nueva fotografía PNG o JPEG (opcional)") MultipartFile photo,

            @Schema(description = "Nuevo documento legal en PDF (opcional)") MultipartFile legalDocument) {
    }

    private record CorrectCandidacyResponse(
            @Schema(description = "Id de la candidatura", example = "31") Long id,
            @Schema(description = "Estado en que quedó la solicitud", example = "PENDIENTE") String status) {
    }

    private static final class CorrectCandidacyWebMapper {
        private CorrectCandidacyWebMapper() { }

        static CorrectCandidacyCommand toCommand(Long candidacyId, CorrectCandidacyRequest request,
                Authentication caller) throws IOException {
            return new CorrectCandidacyCommand(candidacyId, Actor.from(caller), request.candidateCui(),
                    request.position(), request.municipalityCode(), bytesOrNull(request.photo()),
                    bytesOrNull(request.legalDocument()));
        }

        private static byte[] bytesOrNull(MultipartFile file) throws IOException {
            return file == null ? null : file.getBytes();
        }
    }
}
