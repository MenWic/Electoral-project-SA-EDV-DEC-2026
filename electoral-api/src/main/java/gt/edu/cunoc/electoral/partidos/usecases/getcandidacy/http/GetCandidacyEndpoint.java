package gt.edu.cunoc.electoral.partidos.usecases.getcandidacy.http;

import gt.edu.cunoc.electoral.partidos.core.readmodel.CandidacyDetails;
import gt.edu.cunoc.electoral.partidos.domain.ReviewRecord;
import gt.edu.cunoc.electoral.partidos.usecases.getcandidacy.core.GetCandidacyQuery;
import gt.edu.cunoc.electoral.partidos.usecases.getcandidacy.core.GetCandidacyUseCase;
import com.fasterxml.jackson.annotation.JsonInclude;
import gt.edu.cunoc.electoral.shared.security.Actor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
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
    @Operation(summary = "Ver candidatura", description = "Pública si está APROBADA. El representante, los "
            + "revisores y el administrador la ven en cualquier estado y con su historial de revisiones.")
    @ApiResponse(responseCode = "200", description = "Ficha de la candidatura")
    @ApiResponse(responseCode = "404", description = "No existe o no es visible para quien consulta")
    public ResponseEntity<GetCandidacyResponse> get(@PathVariable Long candidacyId, Authentication caller) {
        CandidacyDetails details = useCase.execute(new GetCandidacyQuery(candidacyId, Actor.optionalFrom(caller)));
        return ResponseEntity.ok(CandidacyWebMapper.toResponse(details));
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private record GetCandidacyResponse(
            @Schema(example = "31") Long id,
            @Schema(example = "12") Long partyId,
            @Schema(example = "Ana Lucía Pérez López") String candidateNames,
            @Schema(example = "ALCALDIA") String position,
            @Schema(example = "0101") String municipalityCode,
            @Schema(example = "APROBADO") String status,
            @Schema(description = "Solo para representante, revisores y administrador")
            List<CandidacyHistoryEntry> history) {
    }

    private record CandidacyHistoryEntry(
            @Schema(example = "PENDIENTE") String fromStatus,
            @Schema(example = "APROBADO") String toStatus,
            String reason,
            @Schema(description = "Cuenta que hizo el cambio", example = "3") Long performedBy,
            Instant performedAt) {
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
