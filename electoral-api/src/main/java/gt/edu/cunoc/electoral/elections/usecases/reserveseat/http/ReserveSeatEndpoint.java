package gt.edu.cunoc.electoral.elections.usecases.reserveseat.http;

import gt.edu.cunoc.electoral.elections.usecases.reserveseat.core.ReserveSeatCommand;
import gt.edu.cunoc.electoral.elections.usecases.reserveseat.core.ReserveSeatResult;
import gt.edu.cunoc.electoral.elections.usecases.reserveseat.core.ReserveSeatUseCase;
import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// REPR: reserva interna para enrollment-service. PUT con el id de la SAGA: repetirla devuelve la misma mesa
@RestController
@Tag(name = "Interno")
class ReserveSeatEndpoint {
    private final ReserveSeatUseCase useCase;

    ReserveSeatEndpoint(ReserveSeatUseCase useCase) {
        this.useCase = useCase;
    }

    @PutMapping("/internal/v1/seat-reservations/{sagaId}")
    @Operation(summary = "Reservar un lugar",
            description = "Solo enrollment-service. Aparta un lugar en una mesa del municipio; repetirla con el "
                    + "mismo id no ocupa otro. Solo en PROGRAMADA y antes del límite de empadronamiento.")
    @ApiResponse(responseCode = "200", description = "Mesa asignada")
    @ApiResponse(responseCode = "404", description = "La elección no existe")
    @ApiResponse(responseCode = "409", description = "Fuera de fase o de plazo, o reserva ya liberada")
    @ApiResponse(responseCode = "422", description = "Municipio sin mesas o sin lugares")
    @SecurityRequirement(name = "service")
    @PreAuthorize("hasRole('SERVICE')")
    public ReserveSeatResponse reserve(
            @Parameter(description = "Id de la SAGA de empadronamiento; identifica también la reserva",
                    example = "0f8c2b1e-6a4d-4c3b-9e57-1d2f3a4b5c6d")
            @PathVariable UUID sagaId,
            @Valid @RequestBody ReserveSeatRequest request) {
        return ReserveSeatWebMapper.toResponse(useCase.execute(ReserveSeatWebMapper.toCommand(sagaId, request)));
    }

    private record ReserveSeatRequest(
            @Schema(description = "Id interno de la elección", example = "2")
            @NotNull(message = "La elección es obligatoria")
            Long electionId,
            @Schema(description = "Municipio de residencia según RENAP", example = "0901")
            @NotNull(message = "El municipio es obligatorio")
            @Pattern(regexp = MunicipalityCode.FORMAT, message = "El municipio es un código de 4 dígitos")
            String municipalityCode) {
    }

    private record ReserveSeatResponse(
            @Schema(description = "Id interno de la mesa", example = "14") Long tableId,
            @Schema(description = "Código de la mesa dentro de su centro", example = "M-01") String tableCode,
            @Schema(description = "Código del centro de votación", example = "C-0901-01") String centerCode,
            @Schema(description = "Nombre del centro", example = "Escuela de Occidente") String centerName,
            @Schema(description = "Dirección del centro", example = "Zona 1, Quetzaltenango") String centerAddress,
            @Schema(description = "Departamento, código RENAP de 2 dígitos", example = "09") String departmentCode,
            @Schema(description = "Municipio, código RENAP de 4 dígitos", example = "0901") String municipalityCode) {
    }

    // Traduce entre el contrato HTTP y el contrato del caso de uso
    private static final class ReserveSeatWebMapper {
        private ReserveSeatWebMapper() { }

        static ReserveSeatCommand toCommand(UUID sagaId, ReserveSeatRequest request) {
            return new ReserveSeatCommand(sagaId, request.electionId(), request.municipalityCode());
        }

        static ReserveSeatResponse toResponse(ReserveSeatResult result) {
            return new ReserveSeatResponse(result.tableId(), result.tableCode(), result.centerCode(),
                    result.centerName(), result.centerAddress(), result.departmentCode(), result.municipalityCode());
        }
    }
}
