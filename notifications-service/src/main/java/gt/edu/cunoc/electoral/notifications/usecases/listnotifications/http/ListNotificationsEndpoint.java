package gt.edu.cunoc.electoral.notifications.usecases.listnotifications.http;

import gt.edu.cunoc.electoral.notifications.domain.NotificationKind;
import gt.edu.cunoc.electoral.notifications.domain.NotificationStatus;
import gt.edu.cunoc.electoral.notifications.usecases.listnotifications.core.ListNotificationsQuery;
import gt.edu.cunoc.electoral.notifications.usecases.listnotifications.core.ListNotificationsUseCase;
import gt.edu.cunoc.electoral.notifications.usecases.listnotifications.core.NotificationResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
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
    public ResponseEntity<List<NotificationResponse>> list(
            @Parameter(example = "FALLIDA") @RequestParam(required = false) NotificationStatus status,
            @Parameter(example = "PARTY_REVIEW") @RequestParam(required = false) NotificationKind kind,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "La página empieza en 0") int page,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "Mínimo 1")
            @Max(value = 100, message = "Máximo 100") int size,
            @Parameter(example = "createdAt,desc") @RequestParam(defaultValue = "createdAt,desc") String sort) {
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
            @Schema(example = "15") Long id,
            @Schema(example = "demo@example.org") String recipient,
            @Schema(example = "Revisión de partido") String subject,
            @Schema(example = "PARTY_REVIEW") NotificationKind kind,
            @Schema(example = "3") Long referenceId,
            @Schema(example = "FALLIDA") NotificationStatus status,
            @Schema(description = "Intentos realizados", example = "5") int attempts,
            @Schema(example = "No se pudo entregar el correo") String failureReason,
            @Schema(example = "2026-12-19T10:00:00Z") Instant createdAt,
            @Schema(example = "2026-12-19T10:00:01Z") Instant lastAttemptAt,
            @Schema(description = "Próximo intento; vacío si el envío ya terminó", example = "2026-12-19T10:00:11Z")
            Instant nextAttemptAt) {
    }
}
