package gt.edu.cunoc.electoral.partidos.usecases.myrequests.http;

import gt.edu.cunoc.electoral.partidos.core.readmodel.CandidacyDetails;
import gt.edu.cunoc.electoral.partidos.core.readmodel.OwnRequests;
import gt.edu.cunoc.electoral.partidos.core.readmodel.PartyDetails;
import gt.edu.cunoc.electoral.partidos.domain.ReviewRecord;
import gt.edu.cunoc.electoral.partidos.usecases.myrequests.core.MyRequestsQuery;
import gt.edu.cunoc.electoral.partidos.usecases.myrequests.core.MyRequestsUseCase;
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

// REPR: solicitudes propias del representante en una elección, con estado e historial
@RestController
@Tag(name = "Partidos y candidaturas")
class MyRequestsEndpoint {
    private final MyRequestsUseCase useCase;

    MyRequestsEndpoint(MyRequestsUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/elections/{electionCode}/my-requests")
    @PreAuthorize("hasRole('CITIZEN')")
    @SecurityRequirement(name = "bearer")
    @Operation(summary = "Mis solicitudes", description = "El ciudadano ve su partido y sus candidaturas en "
            + "cualquier estado, cada una con su historial de revisiones.")
    @ApiResponse(responseCode = "200", description = "Solicitudes del ciudadano")
    @ApiResponse(responseCode = "404", description = "La elección no existe")
    public ResponseEntity<MyRequestsResponse> mine(
            @Parameter(description = "Código de la elección", example = "GT-2027") @PathVariable String electionCode,
            Authentication caller) {
        OwnRequests own = useCase.execute(new MyRequestsQuery(electionCode, Actor.from(caller).accountId()));
        return ResponseEntity.ok(MyRequestsWebMapper.toResponse(own));
    }

    private record MyRequestsResponse(
            @Schema(description = "Partidos inscritos por el ciudadano") List<PartyRequest> parties,
            @Schema(description = "Candidaturas que postuló") List<CandidacyRequest> candidacies) {
    }

    private record PartyRequest(
            @Schema(description = "Id del partido", example = "12") Long id,
            @Schema(description = "Nombre del partido", example = "Partido Horizonte") String name,
            @Schema(description = "Siglas del partido", example = "HZ") String acronym,
            @Schema(description = "Estado: PENDIENTE, OBSERVADO, APROBADO o RECHAZADO", example = "OBSERVADO")
            String status,
            @Schema(description = "Cambios de estado, del más antiguo al más reciente")
            List<RequestHistoryEntry> history) {
    }

    private record CandidacyRequest(
            @Schema(description = "Id de la candidatura", example = "31") Long id,
            @Schema(description = "Nombre completo del candidato según RENAP", example = "Ana Lucía Pérez López")
            String candidateNames,
            @Schema(description = "Cargo: PRESIDENCIA o ALCALDIA", example = "ALCALDIA") String position,
            @Schema(description = "Municipio de la alcaldía; vacío para presidencia", example = "0101")
            String municipalityCode,
            @Schema(description = "Estado: PENDIENTE, OBSERVADO, APROBADO o RECHAZADO", example = "PENDIENTE")
            String status,
            @Schema(description = "Cambios de estado, del más antiguo al más reciente")
            List<RequestHistoryEntry> history) {
    }

    private record RequestHistoryEntry(
            @Schema(description = "Estado anterior; vacío en la presentación de la solicitud", example = "PENDIENTE")
            String fromStatus,
            @Schema(description = "Estado resultante", example = "OBSERVADO") String toStatus,
            @Schema(description = "Motivo del revisor al observar o rechazar", example = "El teléfono no responde")
            String reason,
            @Schema(description = "Cuenta que hizo el cambio", example = "3") Long performedBy,
            @Schema(description = "Momento del cambio, en UTC", example = "2027-01-10T16:30:00Z") Instant performedAt) {
    }

    private static final class MyRequestsWebMapper {
        private MyRequestsWebMapper() { }

        static MyRequestsResponse toResponse(OwnRequests own) {
            return new MyRequestsResponse(own.parties().stream().map(MyRequestsWebMapper::toParty).toList(),
                    own.candidacies().stream().map(MyRequestsWebMapper::toCandidacy).toList());
        }

        private static PartyRequest toParty(PartyDetails details) {
            var party = details.party();
            return new PartyRequest(party.id(), party.name(), party.acronym(), party.status(),
                    history(details.history()));
        }

        private static CandidacyRequest toCandidacy(CandidacyDetails details) {
            var candidacy = details.candidacy();
            return new CandidacyRequest(candidacy.id(), candidacy.candidateNames(), candidacy.position(),
                    candidacy.municipalityCode(), candidacy.status(), history(details.history()));
        }

        private static List<RequestHistoryEntry> history(List<ReviewRecord> records) {
            return records.stream().map(record -> new RequestHistoryEntry(
                    record.fromStatus() == null ? null : record.fromStatus().name(), record.toStatus().name(),
                    record.reason(), record.performedBy(), record.performedAt())).toList();
        }
    }
}
