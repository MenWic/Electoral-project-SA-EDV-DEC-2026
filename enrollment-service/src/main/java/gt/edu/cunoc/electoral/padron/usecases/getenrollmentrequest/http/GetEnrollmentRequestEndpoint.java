package gt.edu.cunoc.electoral.padron.usecases.getenrollmentrequest.http;

import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentRequestDetails;
import gt.edu.cunoc.electoral.padron.usecases.getenrollmentrequest.core.GetEnrollmentRequestQuery;
import gt.edu.cunoc.electoral.padron.usecases.getenrollmentrequest.core.GetEnrollmentRequestUseCase;
import gt.edu.cunoc.electoral.shared.security.Actor;
import gt.edu.cunoc.electoral.shared.time.GuatemalaTime;
import io.swagger.v3.oas.annotations.Operation;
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

// REPR: consulta de una solicitud con el requestId que entregan las respuestas 503 y 504
@RestController
@Tag(name = "Solicitudes de empadronamiento")
class GetEnrollmentRequestEndpoint {
    private final GetEnrollmentRequestUseCase useCase;

    GetEnrollmentRequestEndpoint(GetEnrollmentRequestUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/elections/{electionCode}/enrollment-requests/{requestId}")
    @Operation(summary = "Consultar una solicitud",
            description = "El ciudadano ve las suyas y el administrador, todas.")
    @ApiResponse(responseCode = "200", description = "Estado, motivo y pasos de la solicitud")
    @ApiResponse(responseCode = "404", description = "No existe o es de otro ciudadano")
    @SecurityRequirement(name = "bearer")
    @PreAuthorize("hasAnyRole('CITIZEN', 'ADMIN')")
    public GetEnrollmentRequestResponse get(@PathVariable String electionCode, @PathVariable UUID requestId,
            Authentication authentication) {
        return GetEnrollmentRequestWebMapper.toResponse(useCase.execute(
                new GetEnrollmentRequestQuery(electionCode, requestId, Actor.from(authentication))));
    }

    private record GetEnrollmentRequestResponse(
            UUID requestId,
            @Schema(description = "INICIADA, COMPLETADA, FALLIDA, COMPENSANDO o COMPENSADA", example = "COMPENSADA")
            String status,
            @Schema(description = "Por qué no se completó; nulo si no falló", nullable = true) String failureReason,
            OffsetDateTime startedAt,
            List<GetEnrollmentRequestStep> steps) {
    }

    private record GetEnrollmentRequestStep(
            @Schema(example = "LUGAR_RESERVADO") String name,
            OffsetDateTime occurredAt) {
    }

    // Traduce del readmodel al contrato HTTP
    private static final class GetEnrollmentRequestWebMapper {
        private GetEnrollmentRequestWebMapper() { }

        static GetEnrollmentRequestResponse toResponse(EnrollmentRequestDetails request) {
            return new GetEnrollmentRequestResponse(request.id(), request.status().name(),
                    request.failureReason(), GuatemalaTime.toOffset(request.startedAt()),
                    request.steps().stream()
                            .map(step -> new GetEnrollmentRequestStep(step.name().name(),
                                    GuatemalaTime.toOffset(step.occurredAt())))
                            .toList());
        }
    }
}
