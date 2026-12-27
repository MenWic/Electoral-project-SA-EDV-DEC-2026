package gt.edu.cunoc.electoral.padron.usecases.listenrollmentrequests.http;

import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentRequestDetails;
import gt.edu.cunoc.electoral.padron.domain.SagaStatus;
import gt.edu.cunoc.electoral.padron.usecases.listenrollmentrequests.core.ListEnrollmentRequestsQuery;
import gt.edu.cunoc.electoral.padron.usecases.listenrollmentrequests.core.ListEnrollmentRequestsUseCase;
import gt.edu.cunoc.electoral.shared.time.GuatemalaTime;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// REPR: ejecuciones de la SAGA para administración, con la cuenta del ciudadano y sin su CUI
@RestController
@Tag(name = "Solicitudes de empadronamiento")
class ListEnrollmentRequestsEndpoint {
    private final ListEnrollmentRequestsUseCase useCase;

    ListEnrollmentRequestsEndpoint(ListEnrollmentRequestsUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/elections/{electionCode}/enrollment-requests")
    @Operation(summary = "Solicitudes de empadronamiento",
            description = "Ejecuciones de la SAGA con sus pasos y su motivo de fallo, las más recientes primero.")
    @SecurityRequirement(name = "bearer")
    @PreAuthorize("hasRole('ADMIN')")
    public List<EnrollmentRequestRow> list(@PathVariable String electionCode,
            @RequestParam(required = false) SagaStatus status,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "La página empieza en 0") int page,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "El tamaño mínimo de página es 1")
            @Max(value = 100, message = "El tamaño máximo de página es 100") int size) {
        return useCase.execute(new ListEnrollmentRequestsQuery(electionCode, status, page, size)).stream()
                .map(ListEnrollmentRequestsWebMapper::toResponse)
                .toList();
    }

    private record EnrollmentRequestRow(
            UUID requestId,
            @Schema(example = "61") Long citizenAccountId,
            @Schema(description = "INICIADA, COMPLETADA, FALLIDA, COMPENSANDO o COMPENSADA", example = "COMPENSADA")
            String status,
            @Schema(description = "Por qué no se completó; nulo si no falló", nullable = true) String failureReason,
            OffsetDateTime startedAt,
            List<EnrollmentRequestRowStep> steps) {
    }

    private record EnrollmentRequestRowStep(
            @Schema(example = "LUGAR_RESERVADO") String name,
            OffsetDateTime occurredAt) {
    }

    // Traduce del readmodel al contrato HTTP
    private static final class ListEnrollmentRequestsWebMapper {
        private ListEnrollmentRequestsWebMapper() { }

        static EnrollmentRequestRow toResponse(EnrollmentRequestDetails request) {
            return new EnrollmentRequestRow(request.id(), request.citizenAccountId(), request.status().name(),
                    request.failureReason(), GuatemalaTime.toOffset(request.startedAt()),
                    request.steps().stream()
                            .map(step -> new EnrollmentRequestRowStep(step.name().name(),
                                    GuatemalaTime.toOffset(step.occurredAt())))
                            .toList());
        }
    }
}
