package gt.edu.cunoc.electoral.elections.usecases.updatevotingcenter.http;

import gt.edu.cunoc.electoral.elections.usecases.updatevotingcenter.core.UpdateVotingCenterCommand;
import gt.edu.cunoc.electoral.elections.usecases.updatevotingcenter.core.UpdateVotingCenterResult;
import gt.edu.cunoc.electoral.elections.usecases.updatevotingcenter.core.UpdateVotingCenterUseCase;
import gt.edu.cunoc.electoral.shared.values.MunicipalityCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// REPR: un Endpoint por operación; solo traduce HTTP y delega en el caso de uso
@RestController
@Tag(name = "Centros y mesas")
class UpdateVotingCenterEndpoint {
    private final UpdateVotingCenterUseCase useCase;

    UpdateVotingCenterEndpoint(UpdateVotingCenterUseCase useCase) {
        this.useCase = useCase;
    }

    @PutMapping("/api/v1/elections/{electionCode}/centers/{centerCode}")
    @Operation(summary = "Editar centro", 
            description = "Solo en CONFIGURACION; no deja sin centro a un municipio con alcaldías activas.")
    @SecurityRequirement(name = "bearer")
    @PreAuthorize("hasRole('ADMIN')")
    public UpdateVotingCenterResponse update(@PathVariable String electionCode, @PathVariable String centerCode,
            @Valid @RequestBody UpdateVotingCenterRequest request) {
        UpdateVotingCenterResult result = useCase.execute(new UpdateVotingCenterCommand(electionCode, centerCode,
                request.name(), request.address(), request.departmentCode(), request.municipalityCode()));
        return new UpdateVotingCenterResponse(result.code(), result.name(), result.address(),
                result.departmentCode(), result.municipalityCode());
    }

    private record UpdateVotingCenterRequest(
            @Schema(example = "Escuela Oficial Urbana Mixta")
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 120, message = "El nombre admite como máximo 120 caracteres")
            String name,

            @Schema(example = "5a avenida 10-20, zona 1")
            @NotBlank(message = "La dirección es obligatoria")
            @Size(max = 200, message = "La dirección admite como máximo 200 caracteres")
            String address,

            @Schema(example = "01")
            @NotBlank(message = "El departamento es obligatorio")
            @Pattern(regexp = "\\d{2}", message = "El departamento es un código de 2 dígitos de RENAP")
            String departmentCode,

            @Schema(example = "0101")
            @NotBlank(message = "El municipio es obligatorio")
            @Pattern(regexp = MunicipalityCode.FORMAT, message = "El municipio es un código de 4 dígitos de RENAP")
            String municipalityCode) {
    }

    private record UpdateVotingCenterResponse(String code, String name, String address, String departmentCode,
            String municipalityCode) {
    }
}
