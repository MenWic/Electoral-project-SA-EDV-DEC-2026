package gt.edu.cunoc.electoral.padron.usecases.getmyenrollmentrequest.http;

import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentRequestDetails;
import gt.edu.cunoc.electoral.padron.usecases.getmyenrollmentrequest.core.GetMyEnrollmentRequestQuery;
import gt.edu.cunoc.electoral.padron.usecases.getmyenrollmentrequest.core.GetMyEnrollmentRequestUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import gt.edu.cunoc.electoral.shared.time.GuatemalaTime;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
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
    @SecurityRequirement(name = "bearer")
    @PreAuthorize("hasRole('CITIZEN')")
    public GetMyEnrollmentRequestResponse get(@PathVariable String electionCode, Authentication authentication) {
        return GetMyEnrollmentRequestWebMapper.toResponse(useCase.execute(
                new GetMyEnrollmentRequestQuery(electionCode, Actor.from(authentication).accountId())));
    }

    private record GetMyEnrollmentRequestResponse(
            UUID requestId,
            @Schema(description = "INICIADA, COMPLETADA, FALLIDA, COMPENSANDO o COMPENSADA", example = "COMPENSADA")
            String status,
            @Schema(description = "Por qué no se completó; nulo si no falló", nullable = true) String failureReason,
            OffsetDateTime startedAt,
            List<GetMyEnrollmentRequestStep> steps) {
    }

    private record GetMyEnrollmentRequestStep(
            @Schema(example = "LUGAR_RESERVADO") String name,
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
