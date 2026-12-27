package gt.edu.cunoc.electoral.elections.usecases.updateelection.http;

import gt.edu.cunoc.electoral.elections.core.readmodel.ElectionDetails;
import gt.edu.cunoc.electoral.elections.usecases.updateelection.core.UpdateElectionCommand;
import gt.edu.cunoc.electoral.elections.usecases.updateelection.core.UpdateElectionUseCase;
import gt.edu.cunoc.electoral.shared.time.GuatemalaTime;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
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
    @ApiResponse(responseCode = "200", description = "Elección actualizada")
    @ApiResponse(responseCode = "404", description = "La elección no existe")
    @ApiResponse(responseCode = "409", description = "La elección ya no está en CONFIGURACION")
    @ApiResponse(responseCode = "422", description = "Los plazos no respetan el orden del calendario")
    @SecurityRequirement(name = "bearer")
    @PreAuthorize("hasRole('ADMIN')")
    public UpdateElectionResponse update(
            @Parameter(description = "Código de la elección", example = "GT-2027") @PathVariable String code,
            @Valid @RequestBody UpdateElectionRequest request) {
        return UpdateElectionWebMapper.toResponse(useCase.execute(UpdateElectionWebMapper.toCommand(code, request)));
    }

    private record UpdateElectionRequest(
            @Schema(description = "Nombre de la elección", example = "Elecciones generales 2027")
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 120, message = "El nombre admite como máximo 120 caracteres")
            String name,

            @Schema(description = "Límite para inscribir partidos, hora de Guatemala", example = "2027-01-15T18:00:00")
            @NotNull(message = "El límite de inscripción de partidos es obligatorio")
            LocalDateTime partyDeadline,

            @Schema(description = "Límite para postular; posterior al de partidos", example = "2027-02-15T18:00:00")
            @NotNull(message = "El límite de inscripción de candidaturas es obligatorio")
            LocalDateTime candidacyDeadline,

            @Schema(description = "Límite para empadronarse; posterior al de candidaturas",
                    example = "2027-05-31T18:00:00")
            @NotNull(message = "El límite de empadronamiento es obligatorio")
            LocalDateTime enrollmentDeadline,

            @Schema(description = "Inicio de la jornada; no antes del límite de empadronamiento",
                    example = "2027-06-20T07:00:00")
            @NotNull(message = "El inicio de la jornada es obligatorio")
            LocalDateTime startsAt,

            @Schema(description = "Cierre de la jornada; posterior al inicio", example = "2027-06-20T18:00:00")
            @NotNull(message = "El cierre de la jornada es obligatorio")
            LocalDateTime closesAt) {
    }

    private record UpdateElectionResponse(
            @Schema(description = "Código único de la elección", example = "GT-2027") String code,
            @Schema(description = "Nombre de la elección", example = "Elecciones generales 2027") String name,
            @Schema(description = "Estado: CONFIGURACION, PROGRAMADA, ABIERTA, CERRADA o PUBLICADA",
                    example = "CONFIGURACION")
            String status,
            @Schema(description = "Límite para inscribir partidos", example = "2027-01-15T18:00:00-06:00")
            OffsetDateTime partyDeadline,
            @Schema(description = "Límite para postular candidaturas", example = "2027-02-15T18:00:00-06:00")
            OffsetDateTime candidacyDeadline,
            @Schema(description = "Límite para empadronarse", example = "2027-05-31T18:00:00-06:00")
            OffsetDateTime enrollmentDeadline,
            @Schema(description = "Inicio de la jornada", example = "2027-06-20T07:00:00-06:00")
            OffsetDateTime startsAt,
            @Schema(description = "Cierre de la jornada", example = "2027-06-20T18:00:00-06:00")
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
