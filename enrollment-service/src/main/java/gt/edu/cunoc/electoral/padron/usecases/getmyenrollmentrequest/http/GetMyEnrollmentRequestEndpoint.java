package gt.edu.cunoc.electoral.padron.usecases.getmyenrollmentrequest.http;

import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentRequestDetails;
import gt.edu.cunoc.electoral.padron.usecases.getmyenrollmentrequest.core.GetMyEnrollmentRequestQuery;
import gt.edu.cunoc.electoral.padron.usecases.getmyenrollmentrequest.core.GetMyEnrollmentRequestUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import gt.edu.cunoc.electoral.shared.time.GuatemalaTime;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// REPR: el ciudadano consulta cómo terminó su última solicitud; la cuenta sale del token
@RestController
@Tag(name = "Solicitudes de empadronamiento")
class GetMyEnrollmentRequestEndpoint {
    private final GetMyEnrollmentRequestUseCase useCase;

    GetMyEnrollmentRequestEndpoint(GetMyEnrollmentRequestUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/elections/{electionCode}/enrollment-requests/me")
    @Operation(summary = "Mi última solicitud",
            description = "Estado, pasos y motivo de la solicitud más reciente del ciudadano.")
    @ApiResponse(responseCode = "200", description = "Estado, motivo y pasos de la solicitud")
    @ApiResponse(responseCode = "404", description = "La elección no existe o el ciudadano no tiene solicitudes")
    @SecurityRequirement(name = "bearer")
    @PreAuthorize("hasRole('CITIZEN')")
    public GetMyEnrollmentRequestResponse get(
            @Parameter(description = "Código de la elección", example = "GT-2027") @PathVariable String electionCode,
            Authentication authentication) {
        return GetMyEnrollmentRequestWebMapper.toResponse(useCase.execute(
                new GetMyEnrollmentRequestQuery(electionCode, Actor.from(authentication).accountId())));
    }

    private record GetMyEnrollmentRequestResponse(
            @Schema(description = "Id de la solicitud, el mismo de la SAGA",
                    example = "0f8c2b1e-6a4d-4c3b-9e57-1d2f3a4b5c6d")
            UUID requestId,
            @Schema(description = "INICIADA, COMPLETADA, FALLIDA, COMPENSANDO o COMPENSADA", example = "COMPENSADA")
            String status,
            @Schema(description = "Por qué no se completó; nulo si no falló",
                    example = "La asignación de la mesa no respondió a tiempo.", nullable = true)
            String failureReason,
            @Schema(description = "Inicio de la solicitud, hora de Guatemala", example = "2027-05-20T09:15:00-06:00")
            OffsetDateTime startedAt,
            @Schema(description = "Pasos cumplidos, en orden") List<GetMyEnrollmentRequestStep> steps) {
    }

    private record GetMyEnrollmentRequestStep(
            @Schema(description = "SOLICITUD_ACEPTADA, CIUDADANO_VERIFICADO, RESERVA_INTENTADA, LUGAR_RESERVADO, "
                    + "PADRON_REGISTRADO o LUGAR_LIBERADO",
                    example = "LUGAR_RESERVADO")
            String name,
            @Schema(description = "Momento en que se cumplió el paso, hora de Guatemala",
                    example = "2027-05-20T09:15:01-06:00")
            OffsetDateTime occurredAt) {
    }

    // Traduce del readmodel al contrato HTTP
    private static final class GetMyEnrollmentRequestWebMapper {
        private GetMyEnrollmentRequestWebMapper() { }

        static GetMyEnrollmentRequestResponse toResponse(EnrollmentRequestDetails request) {
            return new GetMyEnrollmentRequestResponse(request.id(), request.status().name(),
                    request.failureReason(), GuatemalaTime.toOffset(request.startedAt()),
                    request.steps().stream()
                            .map(step -> new GetMyEnrollmentRequestStep(step.name().name(),
                                    GuatemalaTime.toOffset(step.occurredAt())))
                            .toList());
        }
    }
}
