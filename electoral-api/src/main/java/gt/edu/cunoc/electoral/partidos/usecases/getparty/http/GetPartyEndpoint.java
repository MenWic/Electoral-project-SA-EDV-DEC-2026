package gt.edu.cunoc.electoral.partidos.usecases.getparty.http;

import gt.edu.cunoc.electoral.partidos.core.readmodel.PartyDetails;
import gt.edu.cunoc.electoral.partidos.domain.ReviewRecord;
import gt.edu.cunoc.electoral.partidos.usecases.getparty.core.GetPartyQuery;
import gt.edu.cunoc.electoral.partidos.usecases.getparty.core.GetPartyUseCase;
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

// REPR: ficha de un partido; el token es opcional y decide si se ve el historial
@RestController
@Tag(name = "Partidos y candidaturas")
class GetPartyEndpoint {
    private final GetPartyUseCase useCase;

    GetPartyEndpoint(GetPartyUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/parties/{partyId}")
    @PreAuthorize("permitAll()")
    @Operation(summary = "Ver partido", description = "Público si está APROBADO. El representante, los "
            + "revisores y el administrador lo ven en cualquier estado y con su historial de revisiones.")
    @ApiResponse(responseCode = "200", description = "Ficha del partido")
    @ApiResponse(responseCode = "404", description = "No existe o no es visible para quien consulta")
    public ResponseEntity<GetPartyResponse> get(@PathVariable Long partyId, Authentication caller) {
        PartyDetails details = useCase.execute(new GetPartyQuery(partyId, Actor.optionalFrom(caller)));
        return ResponseEntity.ok(PartyWebMapper.toResponse(details));
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private record GetPartyResponse(
            @Schema(example = "12") Long id,
            @Schema(example = "Partido Horizonte") String name,
            @Schema(example = "HZ") String acronym,
            @Schema(example = "55551234") String phone,
            @Schema(example = "APROBADO") String status,
            @Schema(description = "Solo para representante, revisores y administrador")
            List<PartyHistoryEntry> history) {
    }

    private record PartyHistoryEntry(
            @Schema(example = "PENDIENTE") String fromStatus,
            @Schema(example = "OBSERVADO") String toStatus,
            @Schema(example = "El teléfono no responde") String reason,
            @Schema(description = "Cuenta que hizo el cambio", example = "3") Long performedBy,
            Instant performedAt) {
    }

    private static final class PartyWebMapper {
        private PartyWebMapper() { }

        static GetPartyResponse toResponse(PartyDetails details) {
            var party = details.party();
            return new GetPartyResponse(party.id(), party.name(), party.acronym(), party.phone(), party.status(),
                    details.history() == null ? null
                            : details.history().stream().map(PartyWebMapper::toEntry).toList());
        }

        private static PartyHistoryEntry toEntry(ReviewRecord record) {
            String from = record.fromStatus() == null ? null : record.fromStatus().name();
            return new PartyHistoryEntry(from, record.toStatus().name(), record.reason(), record.performedBy(),
                    record.performedAt());
        }
    }
}
