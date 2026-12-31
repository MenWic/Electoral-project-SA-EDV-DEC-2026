package gt.edu.cunoc.electoral.notifications.usecases.listnotifications.http;

import gt.edu.cunoc.electoral.notifications.domain.NotificationKind;
import gt.edu.cunoc.electoral.notifications.domain.NotificationStatus;
import gt.edu.cunoc.electoral.notifications.usecases.listnotifications.core.ListNotificationsQuery;
import gt.edu.cunoc.electoral.notifications.usecases.listnotifications.core.ListNotificationsUseCase;
import gt.edu.cunoc.electoral.notifications.usecases.listnotifications.core.NotificationResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Instant;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// REPR: registro de notificaciones (sin el cuerpo del correo), solo para administración
@RestController
@Tag(name = "Notificaciones")
class ListNotificationsEndpoint {
    private final ListNotificationsUseCase useCase;

    ListNotificationsEndpoint(ListNotificationsUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/api/v1/notifications")
    @SecurityRequirement(name = "bearer")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Consultar notificaciones", description = "Solo para administración. "
            + "Orden por fecha de creación e identificador, sin el cuerpo del correo. "
            + "PENDIENTE puede llevar intentos fallidos: se reintenta hasta el máximo configurado y después queda "
            + "FALLIDA.")
    @ApiResponse(responseCode = "200", description = "Notificaciones de la página")
    public ResponseEntity<List<NotificationResponse>> list(
            @Parameter(description = "Estado del envío", example = "FALLIDA")
            @RequestParam(required = false) NotificationStatus status,
            @Parameter(description = "Trámite que originó el correo", example = "PARTY_REVIEW")
            @RequestParam(required = false) NotificationKind kind,
            @Parameter(description = "Página, desde 0")
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "La página empieza en 0") int page,
            @Parameter(description = "Elementos por página, de 1 a 100")
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "Mínimo 1")
            @Max(value = 100, message = "Máximo 100") int size,
            @Parameter(description = "createdAt o id, seguido de asc o desc", example = "createdAt,desc")
            @RequestParam(defaultValue = "createdAt,desc") String sort) {
        var query = new ListNotificationsQuery(status, kind, page, size, sort);
        return ResponseEntity.ok(useCase.execute(query).stream()
                .map(ListNotificationsEndpoint::toResponse)
                .toList());
    }

    private static NotificationResponse toResponse(NotificationResult notification) {
        return new NotificationResponse(notification.id(), notification.recipient(), notification.subject(),
                notification.kind(), notification.referenceId(), notification.status(), notification.attempts(),
                notification.failureReason(), notification.createdAt(), notification.lastAttemptAt(),
                notification.nextAttemptAt());
    }

    private record NotificationResponse(
            @Schema(description = "Id de la notificación", example = "15") Long id,
            @Schema(description = "Correo del destinatario", example = "demo@example.org") String recipient,
            @Schema(description = "Asunto del correo", example = "Revisión de partido") String subject,
            @Schema(description = "Trámite que originó el correo", example = "PARTY_REVIEW") NotificationKind kind,
            @Schema(description = "Id del trámite dentro de su tipo", example = "3") Long referenceId,
            @Schema(description = "PENDIENTE mientras queden intentos; ENVIADA y FALLIDA son finales",
                    example = "FALLIDA")
            NotificationStatus status,
            @Schema(description = "Intentos realizados", example = "5") int attempts,
            @Schema(description = "Motivo del último intento fallido", example = "No se pudo entregar el correo")
            String failureReason,
            @Schema(description = "Momento en que se registró, en UTC", example = "2026-12-19T10:00:00Z")
            Instant createdAt,
            @Schema(description = "Último intento de envío, en UTC", example = "2026-12-19T10:00:01Z")
            Instant lastAttemptAt,
            @Schema(description = "Próximo intento; vacío si el envío ya terminó", example = "2026-12-19T10:00:11Z")
            Instant nextAttemptAt) {
    }
}
