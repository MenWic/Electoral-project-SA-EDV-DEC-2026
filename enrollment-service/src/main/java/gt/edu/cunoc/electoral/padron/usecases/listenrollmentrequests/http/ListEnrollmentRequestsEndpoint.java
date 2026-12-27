package gt.edu.cunoc.electoral.padron.usecases.listenrollmentrequests.http;

import gt.edu.cunoc.electoral.padron.core.readmodel.EnrollmentRequestDetails;
import gt.edu.cunoc.electoral.padron.domain.SagaStatus;
import gt.edu.cunoc.electoral.padron.usecases.listenrollmentrequests.core.ListEnrollmentRequestsQuery;
import gt.edu.cunoc.electoral.padron.usecases.listenrollmentrequests.core.ListEnrollmentRequestsUseCase;
import gt.edu.cunoc.electoral.shared.time.GuatemalaTime;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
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
    @ApiResponse(responseCode = "200", description = "Solicitudes de la página")
    @ApiResponse(responseCode = "404", description = "La elección no existe")
    @SecurityRequirement(name = "bearer")
    @PreAuthorize("hasRole('ADMIN')")
    public List<EnrollmentRequestRow> list(
            @Parameter(description = "Código de la elección", example = "GT-2027") @PathVariable String electionCode,
            @Parameter(description = "Estado de la SAGA", example = "COMPENSADA")
            @RequestParam(required = false) SagaStatus status,
            @Parameter(description = "Página, desde 0")
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "La página empieza en 0") int page,
            @Parameter(description = "Elementos por página, de 1 a 100")
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "El tamaño mínimo de página es 1")
            @Max(value = 100, message = "El tamaño máximo de página es 100") int size) {
        return useCase.execute(new ListEnrollmentRequestsQuery(electionCode, status, page, size)).stream()
                .map(ListEnrollmentRequestsWebMapper::toResponse)
                .toList();
    }

    private record EnrollmentRequestRow(
            @Schema(description = "Id de la solicitud, el mismo de la SAGA",
                    example = "0f8c2b1e-6a4d-4c3b-9e57-1d2f3a4b5c6d")
            UUID requestId,
            @Schema(description = "Cuenta del ciudadano; el CUI no se muestra", example = "61") Long citizenAccountId,
            @Schema(description = "INICIADA, COMPLETADA, FALLIDA, COMPENSANDO o COMPENSADA", example = "COMPENSADA")
            String status,
            @Schema(description = "Por qué no se completó; nulo si no falló",
                    example = "La asignación de la mesa no respondió a tiempo.", nullable = true)
            String failureReason,
            @Schema(description = "Inicio de la solicitud, hora de Guatemala", example = "2027-05-20T09:15:00-06:00")
            OffsetDateTime startedAt,
            @Schema(description = "Pasos cumplidos, en orden") List<EnrollmentRequestRowStep> steps) {
    }

    private record EnrollmentRequestRowStep(
            @Schema(description = "SOLICITUD_ACEPTADA, CIUDADANO_VERIFICADO, RESERVA_INTENTADA, LUGAR_RESERVADO, "
                    + "PADRON_REGISTRADO o LUGAR_LIBERADO",
                    example = "LUGAR_RESERVADO")
            String name,
            @Schema(description = "Momento en que se cumplió el paso, hora de Guatemala",
                    example = "2027-05-20T09:15:01-06:00")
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
