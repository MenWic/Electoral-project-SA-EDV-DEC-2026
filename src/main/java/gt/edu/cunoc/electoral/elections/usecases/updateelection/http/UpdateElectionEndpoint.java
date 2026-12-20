package gt.edu.cunoc.electoral.elections.usecases.updateelection.http;

import gt.edu.cunoc.electoral.elections.core.readmodel.ElectionDetails;
import gt.edu.cunoc.electoral.elections.usecases.updateelection.core.UpdateElectionCommand;
import gt.edu.cunoc.electoral.elections.usecases.updateelection.core.UpdateElectionUseCase;
import gt.edu.cunoc.electoral.shared.time.GuatemalaTime;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// REPR: un Endpoint por operación; solo traduce HTTP y delega en el caso de uso
@RestController
@Tag(name = "Elecciones")
class UpdateElectionEndpoint {
    private final UpdateElectionUseCase useCase;

    UpdateElectionEndpoint(UpdateElectionUseCase useCase) {
        this.useCase = useCase;
    }

    @PutMapping("/api/v1/elections/{code}")
    @Operation(summary = "Editar elección", description = "Nombre y calendario, solo en CONFIGURACION.")
    @SecurityRequirement(name = "bearer")
    @PreAuthorize("hasRole('ADMIN')")
    public UpdateElectionResponse update(@PathVariable String code,
            @Valid @RequestBody UpdateElectionRequest request) {
        return UpdateElectionWebMapper.toResponse(useCase.execute(UpdateElectionWebMapper.toCommand(code, request)));
    }

    private record UpdateElectionRequest(
            @Schema(example = "Elecciones generales 2027")
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 120, message = "El nombre admite como máximo 120 caracteres")
            String name,

            @Schema(description = "Hora de Guatemala", example = "2027-01-15T18:00:00")
            @NotNull(message = "El límite de inscripción de partidos es obligatorio")
            LocalDateTime partyDeadline,

            @Schema(example = "2027-02-15T18:00:00")
            @NotNull(message = "El límite de inscripción de candidaturas es obligatorio")
            LocalDateTime candidacyDeadline,

            @Schema(example = "2027-05-31T18:00:00")
            @NotNull(message = "El límite de empadronamiento es obligatorio")
            LocalDateTime enrollmentDeadline,

            @Schema(description = "Hora de Guatemala", example = "2027-06-20T07:00:00")
            @NotNull(message = "El inicio de la jornada es obligatorio")
            LocalDateTime startsAt,

            @Schema(example = "2027-06-20T18:00:00")
            @NotNull(message = "El cierre de la jornada es obligatorio")
            LocalDateTime closesAt) {
    }

    private record UpdateElectionResponse(String code, String name, String status, OffsetDateTime partyDeadline,
            OffsetDateTime candidacyDeadline, OffsetDateTime enrollmentDeadline, OffsetDateTime startsAt,
            OffsetDateTime closesAt) {
    }

    // Traduce entre el contrato HTTP y el contrato del caso de uso
    private static final class UpdateElectionWebMapper {
        private UpdateElectionWebMapper() { }

        static UpdateElectionCommand toCommand(String code, UpdateElectionRequest request) {
            return new UpdateElectionCommand(code, request.name(),
                    GuatemalaTime.toInstant(request.partyDeadline()),
                    GuatemalaTime.toInstant(request.candidacyDeadline()),
                    GuatemalaTime.toInstant(request.enrollmentDeadline()),
                    GuatemalaTime.toInstant(request.startsAt()), GuatemalaTime.toInstant(request.closesAt()));
        }

        static UpdateElectionResponse toResponse(ElectionDetails election) {
            return new UpdateElectionResponse(election.code(), election.name(), election.status(),
                    GuatemalaTime.toOffset(election.partyDeadline()),
                    GuatemalaTime.toOffset(election.candidacyDeadline()),
                    GuatemalaTime.toOffset(election.enrollmentDeadline()),
                    GuatemalaTime.toOffset(election.startsAt()), GuatemalaTime.toOffset(election.closesAt()));
        }
    }
}
