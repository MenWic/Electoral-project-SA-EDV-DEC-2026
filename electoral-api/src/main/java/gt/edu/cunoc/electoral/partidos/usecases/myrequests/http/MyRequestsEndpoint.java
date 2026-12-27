package gt.edu.cunoc.electoral.partidos.usecases.myrequests.http;

import gt.edu.cunoc.electoral.partidos.core.readmodel.CandidacyDetails;
import gt.edu.cunoc.electoral.partidos.core.readmodel.OwnRequests;
import gt.edu.cunoc.electoral.partidos.core.readmodel.PartyDetails;
import gt.edu.cunoc.electoral.partidos.domain.ReviewRecord;
import gt.edu.cunoc.electoral.partidos.usecases.myrequests.core.MyRequestsQuery;
import gt.edu.cunoc.electoral.partidos.usecases.myrequests.core.MyRequestsUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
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
    public ResponseEntity<MyRequestsResponse> mine(@PathVariable String electionCode, Authentication caller) {
        OwnRequests own = useCase.execute(new MyRequestsQuery(electionCode, Actor.from(caller).accountId()));
        return ResponseEntity.ok(MyRequestsWebMapper.toResponse(own));
    }

    private record MyRequestsResponse(List<PartyRequest> parties, List<CandidacyRequest> candidacies) {
    }

    private record PartyRequest(
            @Schema(example = "12") Long id,
            @Schema(example = "Partido Horizonte") String name,
            @Schema(example = "HZ") String acronym,
            @Schema(example = "OBSERVADO") String status,
            List<RequestHistoryEntry> history) {
    }

    private record CandidacyRequest(
            @Schema(example = "31") Long id,
            @Schema(example = "Ana Lucía Pérez López") String candidateNames,
            @Schema(example = "ALCALDIA") String position,
            @Schema(example = "0101") String municipalityCode,
            @Schema(example = "PENDIENTE") String status,
            List<RequestHistoryEntry> history) {
    }

    private record RequestHistoryEntry(String fromStatus, String toStatus, String reason, Long performedBy,
            Instant performedAt) {
    }

    private static final class MyRequestsWebMapper {
        private MyRequestsWebMapper() { }

        static MyRequestsResponse toResponse(OwnRequests own) {
            return new MyRequestsResponse(own.parties().stream().map(MyRequestsWebMapper::toParty).toList(),
                    own.candidacies().stream().map(MyRequestsWebMapper::toCandidacy).toList());
        }

        private static PartyRequest toParty(PartyDetails details) {
            var party = details.party();
            return new PartyRequest(party.id(), party.name(), party.acronym(), party.status(), history(details.history()));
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
