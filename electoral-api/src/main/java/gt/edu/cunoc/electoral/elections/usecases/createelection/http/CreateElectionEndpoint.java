package gt.edu.cunoc.electoral.elections.usecases.createelection.http;

import gt.edu.cunoc.electoral.elections.core.readmodel.ElectionDetails;
import gt.edu.cunoc.electoral.elections.usecases.createelection.core.CreateElectionCommand;
import gt.edu.cunoc.electoral.elections.usecases.createelection.core.CreateElectionUseCase;
import gt.edu.cunoc.electoral.shared.time.GuatemalaTime;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// REPR: un Endpoint por operación; solo traduce HTTP y delega en el caso de uso
// Las fechas llegan sin zona y se interpretan en hora de Guatemala
@RestController
@Tag(name = "Elecciones")
class CreateElectionEndpoint {
    private final CreateElectionUseCase useCase;

    CreateElectionEndpoint(CreateElectionUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping("/api/v1/elections")
    @Operation(summary = "Crear elección", 
            description = "Crea la elección en CONFIGURACION con su calendario (hora de Guatemala).")
    @ApiResponse(responseCode = "201", description = "Elección creada en CONFIGURACION")
    @SecurityRequirement(name = "bearer")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CreateElectionResponse> create(@Valid @RequestBody CreateElectionRequest request) {
        ElectionDetails created = useCase.execute(CreateElectionWebMapper.toCommand(request));
        return ResponseEntity.created(URI.create("/api/v1/elections/" + created.code()))
                .body(CreateElectionWebMapper.toResponse(created));
    }

    private record CreateElectionRequest(
            @Schema(example = "GT-2027")
            @NotBlank(message = "El código es obligatorio")
            @Pattern(regexp = "[A-Za-z0-9-]{3,20}",
                    message = "El código admite de 3 a 20 letras, números o guiones")
            String code,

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

    private record CreateElectionResponse(String code, String name, String status, OffsetDateTime partyDeadline,
            OffsetDateTime candidacyDeadline, OffsetDateTime enrollmentDeadline, OffsetDateTime startsAt,
            OffsetDateTime closesAt) {
    }

    // Traduce entre el contrato HTTP y el contrato del caso de uso
    private static final class CreateElectionWebMapper {
        private CreateElectionWebMapper() { }

        static CreateElectionCommand toCommand(CreateElectionRequest request) {
            return new CreateElectionCommand(request.code(), request.name(),
                    GuatemalaTime.toInstant(request.partyDeadline()),
                    GuatemalaTime.toInstant(request.candidacyDeadline()),
                    GuatemalaTime.toInstant(request.enrollmentDeadline()),
                    GuatemalaTime.toInstant(request.startsAt()), GuatemalaTime.toInstant(request.closesAt()));
        }

        static CreateElectionResponse toResponse(ElectionDetails election) {
            return new CreateElectionResponse(election.code(), election.name(), election.status(),
                    GuatemalaTime.toOffset(election.partyDeadline()),
                    GuatemalaTime.toOffset(election.candidacyDeadline()),
                    GuatemalaTime.toOffset(election.enrollmentDeadline()),
                    GuatemalaTime.toOffset(election.startsAt()), GuatemalaTime.toOffset(election.closesAt()));
        }
    }
}
