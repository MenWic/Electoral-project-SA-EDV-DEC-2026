package gt.edu.cunoc.electoral.partidos.usecases.getcandidacy.http;

import gt.edu.cunoc.electoral.partidos.core.readmodel.CandidacyDetails;
import gt.edu.cunoc.electoral.partidos.domain.ReviewRecord;
import gt.edu.cunoc.electoral.partidos.usecases.getcandidacy.core.GetCandidacyQuery;
import gt.edu.cunoc.electoral.partidos.usecases.getcandidacy.core.GetCandidacyUseCase;
import com.fasterxml.jackson.annotation.JsonInclude;
import gt.edu.cunoc.electoral.shared.security.Actor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// REPR: ficha de una candidatura, sin CUI ni fecha de nacimiento; el token decide si se ve el historial
@RestController
@Tag(name = "Partidos y candidaturas")
class GetCandidacyEndpoint {
    private final GetCandidacyUseCase useCase;

    GetCandidacyEndpoint(GetCandidacyUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/candidacies/{candidacyId}")
    @PreAuthorize("permitAll()")
    @SecurityRequirement(name = "bearer")
    @Operation(summary = "Ver candidatura", description = "Pública si está APROBADA. El representante, los "
            + "revisores y el administrador la ven en cualquier estado y con su historial de revisiones.")
    @ApiResponse(responseCode = "200", description = "Ficha de la candidatura")
    @ApiResponse(responseCode = "404", description = "No existe o no es visible para quien consulta")
    public ResponseEntity<GetCandidacyResponse> get(
            @Parameter(description = "Id de la candidatura", example = "31") @PathVariable Long candidacyId,
            Authentication caller) {
        CandidacyDetails details = useCase.execute(new GetCandidacyQuery(candidacyId, Actor.optionalFrom(caller)));
        return ResponseEntity.ok(CandidacyWebMapper.toResponse(details));
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private record GetCandidacyResponse(
            @Schema(description = "Id de la candidatura", example = "31") Long id,
            @Schema(description = "Partido que postula", example = "12") Long partyId,
            @Schema(description = "Nombre completo del candidato según RENAP", example = "Ana Lucía Pérez López")
            String candidateNames,
            @Schema(description = "Cargo: PRESIDENCIA o ALCALDIA", example = "ALCALDIA") String position,
            @Schema(description = "Municipio de la alcaldía; vacío para presidencia", example = "0101")
            String municipalityCode,
            @Schema(description = "Estado: PENDIENTE, OBSERVADO, APROBADO o RECHAZADO", example = "APROBADO")
            String status,
            @Schema(description = "Solo para representante, revisores y administrador")
            List<CandidacyHistoryEntry> history) {
    }

    private record CandidacyHistoryEntry(
            @Schema(description = "Estado anterior; vacío en la presentación de la solicitud", example = "PENDIENTE")
            String fromStatus,
            @Schema(description = "Estado resultante", example = "APROBADO") String toStatus,
            @Schema(description = "Motivo del revisor al observar o rechazar", example = "La fotografía no es legible")
            String reason,
            @Schema(description = "Cuenta que hizo el cambio", example = "3") Long performedBy,
            @Schema(description = "Momento del cambio, en UTC", example = "2027-01-10T16:30:00Z") Instant performedAt) {
    }

    private static final class CandidacyWebMapper {
        private CandidacyWebMapper() { }

        static GetCandidacyResponse toResponse(CandidacyDetails details) {
            var candidacy = details.candidacy();
            return new GetCandidacyResponse(candidacy.id(), candidacy.partyId(), candidacy.candidateNames(),
                    candidacy.position(), candidacy.municipalityCode(), candidacy.status(),
                    details.history() == null ? null
                            : details.history().stream().map(CandidacyWebMapper::toEntry).toList());
        }

        private static CandidacyHistoryEntry toEntry(ReviewRecord record) {
            String from = record.fromStatus() == null ? null : record.fromStatus().name();
            return new CandidacyHistoryEntry(from, record.toStatus().name(), record.reason(), record.performedBy(),
                    record.performedAt());
        }
    }
}
